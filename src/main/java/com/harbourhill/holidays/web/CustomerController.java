package com.harbourhill.holidays.web;

import com.harbourhill.holidays.model.Customer;
import com.harbourhill.holidays.service.BookingQueryService;
import com.harbourhill.holidays.service.CustomerService;
import com.harbourhill.holidays.web.dto.BookingSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;
    private final BookingQueryService bookingQueryService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Customer register(@RequestBody Customer customer) {
        return customerService.register(customer);
    }

    @GetMapping("/{id}")
    public Customer get(@PathVariable Long id) {
        return customerService.get(id);
    }

    @PutMapping("/{id}")
    public Customer update(@PathVariable Long id, @RequestBody Customer customer) {
        return customerService.update(id, customer);
    }

    @GetMapping("/{id}/bookings")
    public List<BookingSummary> bookings(@PathVariable Long id,
                                         @RequestParam(defaultValue = "false") boolean cancellable) {
        customerService.get(id);
        return bookingQueryService.forCustomer(id, cancellable);
    }
}
