using System.IdentityModel.Tokens.Jwt;
using System.Security.Claims;
using System.Security.Cryptography;
using Microsoft.IdentityModel.Tokens;

namespace Lonnsverk.PayrollFiling.Auth;

/// <summary>
/// Issues the short-lived tokens other Tallvik services present to the internal API.
/// A token names the calling service; it is not tied to one customer.
/// </summary>
public sealed class ServiceTokenIssuer
{
    private readonly RsaSecurityKey _signingKey;
    private readonly string _issuer;
    private readonly TimeSpan _lifetime;

    public ServiceTokenIssuer(IConfiguration config)
    {
        RSA rsa = RSA.Create();
        rsa.ImportFromPem(File.ReadAllText("/mnt/secrets/service-token-signing.pem"));
        _signingKey = new RsaSecurityKey(rsa) { KeyId = config["KeyVault:ServiceTokenKey"] };
        _issuer = config["ServiceTokens:Issuer"]!;
        _lifetime = TimeSpan.FromMinutes(config.GetValue<int>("ServiceTokens:LifetimeMinutes"));
    }

    public string Issue(string callingService)
    {
        var descriptor = new SecurityTokenDescriptor
        {
            Issuer = _issuer,
            Audience = "payroll-filing",
            Subject = new ClaimsIdentity(new[] { new Claim("svc", callingService) }),
            Expires = DateTime.UtcNow.Add(_lifetime),
            SigningCredentials = new SigningCredentials(_signingKey, SecurityAlgorithms.RsaSha256),
        };
        var handler = new JwtSecurityTokenHandler();
        return handler.WriteToken(handler.CreateToken(descriptor));
    }

    public static TokenValidationParameters ValidationParameters(IConfiguration config)
    {
        RSA rsa = RSA.Create();
        rsa.ImportFromPem(File.ReadAllText("/mnt/secrets/service-token-signing.pub.pem"));
        return new TokenValidationParameters
        {
            ValidIssuer = config["ServiceTokens:Issuer"],
            ValidAudience = "payroll-filing",
            IssuerSigningKey = new RsaSecurityKey(rsa),
            ValidAlgorithms = new[] { SecurityAlgorithms.RsaSha256 },
            ClockSkew = TimeSpan.FromSeconds(30),
        };
    }
}
