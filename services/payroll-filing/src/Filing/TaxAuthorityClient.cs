using System.Net.Http.Headers;

namespace Lonnsverk.PayrollFiling.Filing;

public sealed class TaxAuthorityClient
{
    private readonly HttpClient _http;
    private readonly IConfiguration _config;
    private readonly ReportSigner _signer;

    public TaxAuthorityClient(HttpClient http, IConfiguration config, ReportSigner signer)
    {
        _http = http;
        _config = config;
        _signer = signer;
    }

    public async Task<string> SubmitAsync(string country, string customerOrgNumber, string period, byte[] reportXml)
    {
        SignedReport signed = await _signer.SignAsync(country, reportXml);

        using var content = new MultipartFormDataContent();
        var report = new ByteArrayContent(signed.Xml);
        report.Headers.ContentType = new MediaTypeHeaderValue("application/xml");
        content.Add(report, "report", $"{customerOrgNumber}-{period}.xml");
        content.Add(new StringContent(Convert.ToBase64String(signed.Signature)), "signature");
        content.Add(new StringContent(signed.CertificateThumbprint), "certificate");
        content.Add(new StringContent(signed.Algorithm), "algorithm");

        HttpResponseMessage response = await _http.PostAsync($"{_config[$"Authorities:{country}"]}/reports", content);
        response.EnsureSuccessStatusCode();
        return await response.Content.ReadAsStringAsync();
    }
}
