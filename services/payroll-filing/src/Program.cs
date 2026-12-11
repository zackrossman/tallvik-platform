using Azure.Identity;
using Azure.Security.KeyVault.Certificates;
using Azure.Security.KeyVault.Keys;
using Azure.Storage.Blobs;
using Lonnsverk.PayrollFiling.Archive;
using Lonnsverk.PayrollFiling.Auth;
using Lonnsverk.PayrollFiling.Filing;
using Microsoft.AspNetCore.Authentication.JwtBearer;

var builder = WebApplication.CreateBuilder(args);
var config = builder.Configuration;
var credential = new DefaultAzureCredential();
var vaultUri = new Uri(config["KeyVault:Uri"]!);

builder.Services.AddSingleton(new KeyClient(vaultUri, credential));
builder.Services.AddSingleton(new CertificateClient(vaultUri, credential));
builder.Services.AddSingleton(new BlobServiceClient(new Uri(config["Storage:AccountUrl"]!), credential));
builder.Services.AddSingleton<PayslipArchive>();
builder.Services.AddSingleton<Lonnsverk.PayrollFiling.Controllers.PayslipIndex>();
builder.Services.AddSingleton<ReportSigner>();
builder.Services.AddSingleton<ServiceTokenIssuer>();
builder.Services.AddHttpClient<TaxAuthorityClient>();
builder.Services.AddControllers();

builder.Services
    .AddAuthentication(JwtBearerDefaults.AuthenticationScheme)
    .AddJwtBearer(options =>
    {
        options.TokenValidationParameters = ServiceTokenIssuer.ValidationParameters(config);
    });
builder.Services.AddAuthorization();

var app = builder.Build();
app.UseAuthentication();
app.UseAuthorization();
app.MapControllers();
app.MapGet("/healthz", () => Results.Ok());
app.Run();
