using System.Security.Cryptography;
using Azure.Core;
using Azure.Identity;
using Azure.Security.KeyVault.Keys;
using Azure.Security.KeyVault.Keys.Cryptography;
using Azure.Storage.Blobs;

namespace Lonnsverk.PayrollFiling.Archive;

/// <summary>
/// Stores one month's payslips for a customer. Each batch gets its own AES-256 key,
/// wrapped by the payslip-wrap key in Key Vault. Batches are kept for
/// Storage:RetentionYears and must stay readable for that whole period.
/// </summary>
public sealed class PayslipArchive
{
    private const int NonceBytes = 12;
    private const int TagBytes = 16;

    private readonly BlobContainerClient _container;
    private readonly KeyClient _keys;
    private readonly TokenCredential _credential = new DefaultAzureCredential();
    private readonly string _wrapKeyName;

    public PayslipArchive(BlobServiceClient blobs, KeyClient keys, IConfiguration config)
    {
        _container = blobs.GetBlobContainerClient(config["Storage:PayslipContainer"]);
        _keys = keys;
        _wrapKeyName = config["KeyVault:PayslipWrapKey"]!;
    }

    public async Task<string> StoreAsync(string customerId, string period, byte[] payslipsZip)
    {
        byte[] contentKey = RandomNumberGenerator.GetBytes(32);
        byte[] nonce = RandomNumberGenerator.GetBytes(NonceBytes);
        byte[] ciphertext = new byte[payslipsZip.Length];
        byte[] tag = new byte[TagBytes];
        using (var aes = new AesGcm(contentKey, TagBytes))
        {
            aes.Encrypt(nonce, payslipsZip, ciphertext, tag);
        }

        KeyVaultKey wrapKey = await _keys.GetKeyAsync(_wrapKeyName);
        var crypto = new CryptographyClient(wrapKey.Id, _credential);
        WrapResult wrapped = await crypto.WrapKeyAsync(KeyWrapAlgorithm.RsaOaep256, contentKey);
        CryptographicOperations.ZeroMemory(contentKey);

        string blobName = $"{customerId}/{period}.payslips";
        BlobClient blob = _container.GetBlobClient(blobName);
        using var body = new MemoryStream();
        body.Write(nonce);
        body.Write(tag);
        body.Write(ciphertext);
        body.Position = 0;
        await blob.UploadAsync(body, overwrite: true);
        await blob.SetMetadataAsync(new Dictionary<string, string>
        {
            ["wrappedKey"] = Convert.ToBase64String(wrapped.EncryptedKey),
            ["wrapKeyId"] = wrapKey.Id.ToString(),
            ["wrapAlgorithm"] = KeyWrapAlgorithm.RsaOaep256.ToString(),
        });
        return blobName;
    }

    public async Task<byte[]> ReadAsync(string customerId, string period)
    {
        BlobClient blob = _container.GetBlobClient($"{customerId}/{period}.payslips");
        var properties = await blob.GetPropertiesAsync();
        var metadata = properties.Value.Metadata;

        var crypto = new CryptographyClient(new Uri(metadata["wrapKeyId"]), _credential);
        UnwrapResult unwrapped = await crypto.UnwrapKeyAsync(
            KeyWrapAlgorithm.RsaOaep256, Convert.FromBase64String(metadata["wrappedKey"]));

        using var body = new MemoryStream();
        await blob.DownloadToAsync(body);
        byte[] stored = body.ToArray();
        byte[] plaintext = new byte[stored.Length - NonceBytes - TagBytes];
        using var aes = new AesGcm(unwrapped.Key, TagBytes);
        aes.Decrypt(
            stored.AsSpan(0, NonceBytes),
            stored.AsSpan(NonceBytes + TagBytes),
            stored.AsSpan(NonceBytes, TagBytes),
            plaintext);
        return plaintext;
    }
}
