package com.tallvik.ledger.voucher;

import com.tallvik.ledger.security.CallerContext;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/vouchers")
public class VoucherController {

    private final VoucherRepository vouchers;
    private final CallerContext caller;

    public VoucherController(VoucherRepository vouchers, CallerContext caller) {
        this.vouchers = vouchers;
        this.caller = caller;
    }

    @GetMapping
    public List<Voucher> byPeriod(HttpServletRequest request, @RequestParam int year, @RequestParam int month) {
        return vouchers.findByPeriod(caller.customerId(request), year, month);
    }

    @GetMapping("/search")
    public List<Voucher> search(
            HttpServletRequest request,
            @RequestParam("q") String text,
            @RequestParam(defaultValue = "voucher_date DESC") String sort) {
        return vouchers.search(caller.customerId(request), text, sort);
    }

    @PostMapping
    public Voucher create(HttpServletRequest request, @RequestBody Voucher voucher) {
        String customerId = caller.customerId(request);
        return vouchers.insert(new Voucher(0, customerId, voucher.date(), voucher.counterparty(),
                voucher.description(), voucher.account(), voucher.amount(), voucher.currency()));
    }
}
