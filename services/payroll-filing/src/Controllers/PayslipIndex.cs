using Microsoft.Data.SqlClient;

namespace Lonnsverk.PayrollFiling.Controllers;

public sealed class PayslipIndex
{
    private readonly string _connectionString;

    public PayslipIndex(IConfiguration config)
    {
        _connectionString = config.GetConnectionString("Payroll")!;
    }

    public async Task<IReadOnlyList<PayslipSummary>> ForPeriodAsync(string customerId, string period)
    {
        var result = new List<PayslipSummary>();
        await using var connection = new SqlConnection(_connectionString);
        await connection.OpenAsync();
        await using var command = new SqlCommand(
            "SELECT employee_name, national_id, period, gross, tax, net, bank_account " +
            "FROM payslips WHERE customer_id = @customer AND period = @period ORDER BY employee_name",
            connection);
        command.Parameters.AddWithValue("@customer", customerId);
        command.Parameters.AddWithValue("@period", period);
        await using SqlDataReader reader = await command.ExecuteReaderAsync();
        while (await reader.ReadAsync())
        {
            result.Add(new PayslipSummary(
                reader.GetString(0), reader.GetString(1), reader.GetString(2),
                reader.GetDecimal(3), reader.GetDecimal(4), reader.GetDecimal(5), reader.GetString(6)));
        }
        return result;
    }
}
