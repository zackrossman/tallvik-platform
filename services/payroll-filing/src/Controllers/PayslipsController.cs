using Lonnsverk.PayrollFiling.Archive;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace Lonnsverk.PayrollFiling.Controllers;

/// <summary>Internal API for other Tallvik services.</summary>
[ApiController]
[Authorize]
[Route("internal/payslips")]
public sealed class PayslipsController : ControllerBase
{
    private readonly PayslipArchive _archive;
    private readonly PayslipIndex _index;

    public PayslipsController(PayslipArchive archive, PayslipIndex index)
    {
        _archive = archive;
        _index = index;
    }

    [HttpGet]
    public async Task<IActionResult> List([FromQuery] string customerId, [FromQuery] string period)
    {
        IReadOnlyList<PayslipSummary> summaries = await _index.ForPeriodAsync(customerId, period);
        return Ok(summaries);
    }

    [HttpGet("batch")]
    public async Task<IActionResult> Batch([FromQuery] string customerId, [FromQuery] string period)
    {
        byte[] zip = await _archive.ReadAsync(customerId, period);
        return File(zip, "application/zip", $"{customerId}-{period}.zip");
    }
}

public sealed record PayslipSummary(
    string EmployeeName, string NationalId, string Period, decimal Gross, decimal Tax, decimal Net, string BankAccount);
