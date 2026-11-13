package com.harbourhill.holidays.carhire;

import com.harbourhill.holidays.config.SupplierProperties;
import com.harbourhill.holidays.model.Suppliers;
import com.harbourhill.holidays.service.SupplierException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;

@Slf4j
@Component
public class DriveAwayClient {

    private final RestTemplate restTemplate = new RestTemplate();
    private final SupplierProperties supplierProperties;

    public DriveAwayClient(SupplierProperties supplierProperties) {
        this.supplierProperties = supplierProperties;
    }

    public DriveAwayRentalResponse createRental(String pickupStation, String returnStation, LocalDate pickupDate,
                                                LocalDate returnDate, VehicleGroup group, int driverAge,
                                                String customerReference) {
        DriveAwayRentalRequest request = new DriveAwayRentalRequest();
        request.setAccountNumber(supplierProperties.getDriveaway().getAccountNumber());
        request.setPickupStation(pickupStation);
        request.setReturnStation(returnStation);
        request.setPickupDate(pickupDate.toString());
        request.setReturnDate(returnDate.toString());
        request.setCarGroup(group.getAcrissCode());
        request.setDriverAge(driverAge);
        request.setCustomerReference(customerReference);
        try {
            DriveAwayRentalResponse response = restTemplate.postForObject(
                    supplierProperties.getDriveaway().getBaseUrl() + "/rentals", request, DriveAwayRentalResponse.class);
            log.info("DriveAway rental {} status {}", response.getRentalId(), response.getStatus());
            return response;
        } catch (RestClientException e) {
            throw new SupplierException(Suppliers.DRIVEAWAY, "DriveAway rental failed: " + e.getMessage(), e);
        }
    }

    public void cancelRental(String rentalId) {
        try {
            restTemplate.delete(supplierProperties.getDriveaway().getBaseUrl() + "/rentals/" + rentalId);
        } catch (RestClientException e) {
            throw new SupplierException(Suppliers.DRIVEAWAY, "DriveAway cancellation failed for " + rentalId, e);
        }
    }
}
