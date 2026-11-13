package com.harbourhill.holidays.loyalty;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/loyalty/members")
@RequiredArgsConstructor
public class LoyaltyController {

    private final LoyaltyService loyaltyService;

    @PostMapping
    public ResponseEntity<LoyaltyAccount> enrol(@RequestBody Map<String, String> body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(loyaltyService.enrol(body.get("email")));
    }

    @GetMapping("/{email}")
    public LoyaltyAccount getMember(@PathVariable String email) {
        return loyaltyService.findAccount(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Not a Harbour Rewards member"));
    }

    @GetMapping("/{email}/statement")
    public List<LoyaltyTransaction> statement(@PathVariable String email) {
        getMember(email);
        return loyaltyService.statement(email);
    }

    @PostMapping("/{email}/adjustments")
    public LoyaltyTransaction adjust(@PathVariable String email, @RequestBody PointsAdjustmentRequest request) {
        return loyaltyService.adjust(email, request.getPoints(), request.getReason(), request.getAgent());
    }

    @GetMapping("/{email}/redemption-quote")
    public Map<String, Object> redemptionQuote(@PathVariable String email,
                                               @RequestParam BigDecimal price,
                                               @RequestParam(defaultValue = "50") int maxPercent) {
        int balance = getMember(email).getPointsBalance();
        BigDecimal maxValue = price.multiply(BigDecimal.valueOf(maxPercent)).divide(BigDecimal.valueOf(100));
        int maxPoints = Math.min(balance, maxValue.multiply(BigDecimal.valueOf(PointsCalculator.POINTS_PER_POUND_REDEEMED)).intValue());
        Map<String, Object> quote = new LinkedHashMap<>();
        quote.put("balance", balance);
        quote.put("maxRedeemablePoints", maxPoints);
        quote.put("maxRedeemableValue", PointsCalculator.valueOfPoints(maxPoints));
        return quote;
    }
}
