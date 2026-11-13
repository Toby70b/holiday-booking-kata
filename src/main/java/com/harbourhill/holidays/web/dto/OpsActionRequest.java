package com.harbourhill.holidays.web.dto;

import lombok.Data;

@Data
public class OpsActionRequest {

    private String supplierReference;
    private String reason;
    private String agent;
}
