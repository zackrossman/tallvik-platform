using System.Security.Cryptography;
using System.Security.Cryptography.X509Certificates;
using Azure.Security.KeyVault.Certificates;

namespace Lonnsverk.PayrollFiling.Filing;

/// <summary>
/// Signs a monthly payroll report with the enterprise certificate the country's tax
/// authority issued to Tallvik. The authority's interface specification names the
/// signature algorithm; all three currently require RSA PKCS#1 v1.5 with SHA-256.
/// </summary>
public sealed class ReportSigner
{
    private readonly CertificateClient _certificates;
    private readonly IConfiguration _config;

    public ReportSigner(CertificateClient certificates, IConfiguration config)
    {
        _certificates = certificates;
        _config = config;
    }

    public async Task<SignedReport> SignAsync(string country, byte[] reportXml)
    {
        string name = _config[$"KeyVault:EnterpriseCertificates:{country}"]
            ?? throw new ArgumentException("no enterprise certificate for country", nameof(country));
        X509Certificate2 certificate = (await _certificates.DownloadCertificateAsync(name)).Value;

        using RSA key = certificate.GetRSAPrivateKey()
            ?? throw new InvalidOperationException("enterprise certificate has no RSA key");
        byte[] signature = key.SignData(reportXml, HashAlgorithmName.SHA256, RSASignaturePadding.Pkcs1);

        return new SignedReport(reportXml, signature, certificate.Thumbprint, "RSA-SHA256");
    }
}

public sealed record SignedReport(byte[] Xml, byte[] Signature, string CertificateThumbprint, string Algorithm);
