package com.harbourhill.holidays.service;

import com.harbourhill.holidays.model.Customer;
import com.harbourhill.holidays.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;

    @Transactional
    public Customer register(Customer customer) {
        validate(customer);
        if (customerRepository.existsByEmailIgnoreCase(customer.getEmail())) {
            throw new BookingStateException("A customer with email " + customer.getEmail() + " already exists");
        }
        customer.setId(null);
        customer.setEmail(customer.getEmail().trim().toLowerCase());
        return customerRepository.save(customer);
    }

    public Customer get(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer " + id + " not found"));
    }

    @Transactional
    public Customer update(Long id, Customer changes) {
        Customer customer = get(id);
        validate(changes);
        String newEmail = changes.getEmail().trim().toLowerCase();
        if (!newEmail.equalsIgnoreCase(customer.getEmail()) && customerRepository.existsByEmailIgnoreCase(newEmail)) {
            throw new BookingStateException("A customer with email " + newEmail + " already exists");
        }
        customer.setFirstName(changes.getFirstName());
        customer.setLastName(changes.getLastName());
        customer.setEmail(newEmail);
        customer.setPhone(changes.getPhone());
        customer.setMarketingOptIn(changes.isMarketingOptIn());
        return customerRepository.save(customer);
    }

    private void validate(Customer customer) {
        if (customer.getFirstName() == null || customer.getFirstName().isBlank()
                || customer.getLastName() == null || customer.getLastName().isBlank()) {
            throw new BookingValidationException("First and last name are required");
        }
        if (customer.getEmail() == null || !customer.getEmail().contains("@")) {
            throw new BookingValidationException("A valid email address is required");
        }
    }
}
