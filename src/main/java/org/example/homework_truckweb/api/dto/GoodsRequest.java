package org.example.homework_truckweb.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GoodsRequest(
    @NotBlank @Size(max = 200) String name,
    @NotBlank @Size(max = 100) String goodCode,
    @Size(max = 1000) String description) {}
