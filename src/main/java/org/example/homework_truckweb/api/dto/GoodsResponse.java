package org.example.homework_truckweb.api.dto;

import java.util.UUID;

public record GoodsResponse(UUID id, String name, String goodCode, String description) {}
