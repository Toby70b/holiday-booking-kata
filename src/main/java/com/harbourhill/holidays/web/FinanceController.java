package com.harbourhill.holidays.web;

import com.harbourhill.holidays.model.Refund;
import com.harbourhill.holidays.repository.BookingRepository;
import com.harbourhill.holidays.repository.RefundRepository;
import com.harbourhill.holidays.service.RefundService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/finance")
@RequiredArgsConstructor
public class FinanceController {

    private final RefundService refundService;
    private final BookingRepository bookingRepository;
    private final RefundRepository refundRepository;

    @GetMapping("/refunds")
    public List<Refund> refunds(@RequestParam(defaultValue = "PENDING") String status) {
        return refundService.findByStatus(status);
    }

    @GetMapping("/refunds/booking/{bookingReference}")
    public List<Refund> refundsForBooking(@PathVariable String bookingReference) {
        return refundService.findForBooking(bookingReference);
    }

    @PostMapping("/refunds/{id}/paid")
    public Refund markPaid(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String paidBy = body == null ? "finance" : body.getOrDefault("paidBy", "finance");
        return refundService.markPaid(id, paidBy);
    }

    @GetMapping("/takings")
    public Map<String, Object> takings(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        BigDecimal takings = bookingRepository.sumTakings(from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        BigDecimal discounts = bookingRepository.sumDiscounts(from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        BigDecimal refunds = refundRepository.sumRefunds(from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("from", from);
        result.put("to", to);
        result.put("takings", takings);
        result.put("discountsGiven", discounts);
        result.put("refundsRaised", refunds);
        result.put("net", takings.subtract(refunds));
        return result;
    }
}
