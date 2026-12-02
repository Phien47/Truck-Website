package org.example.homework_truckweb.service;

import java.io.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.example.homework_truckweb.domain.*;
import org.example.homework_truckweb.exception.*;
import org.example.homework_truckweb.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
public class InventoryExcelService {
  private final InventoryTransactionRepository transactions;
  private final UserRepository users;
  private final GoodsRepository goodsCatalog;

  public InventoryExcelService(
      InventoryTransactionRepository transactions,
      UserRepository users,
      GoodsRepository goodsCatalog) {
    this.transactions = transactions;
    this.users = users;
    this.goodsCatalog = goodsCatalog;
  }

  public int importWorkbook(MultipartFile file, String username) {
    if (file.isEmpty()) throw new AppException(ErrorCode.BAD_REQUEST, "Excel file is empty");
    AppUser user =
        users
            .findByUsername(username)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "User not found"));
    int imported = 0;
    try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
      Sheet sheet = workbook.getSheetAt(0);
      for (int index = 1; index <= sheet.getLastRowNum(); index++) {
        Row row = sheet.getRow(index);
        if (row == null || blank(row, 0)) continue;
        try {
          InventoryTransaction tx = new InventoryTransaction();
          tx.setDirection(InventoryDirection.valueOf(text(row, 0).trim().toUpperCase()));
          tx.setGoods(goodsCatalog.findByNameIgnoreCase(text(row, 1)).orElseThrow(
              () -> new IllegalArgumentException("Unknown goods: " + text(row, 1))));
          tx.setQuantity(decimal(row, 2));
          validate(tx);
          tx.setOccurredAt(dateTime(row, 5));
          tx.setResponsible(user);
          transactions.save(tx);
          imported++;
        } catch (Exception e) {
          throw new AppException(
              ErrorCode.BAD_REQUEST,
              "Invalid inventory Excel row " + (index + 1) + ": " + e.getMessage());
        }
      }
      return imported;
    } catch (IOException e) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Unable to read Excel file");
    }
  }

  @Transactional(readOnly = true)
  public byte[] exportWorkbook(String search) {
    List<InventoryTransaction> list =
        search == null || search.isBlank()
            ? transactions.findAll()
            : transactions.findByGoods_NameContainingIgnoreCase(search);
    try (Workbook workbook = new XSSFWorkbook();
        ByteArrayOutputStream output = new ByteArrayOutputStream()) {
      Sheet sheet = workbook.createSheet("Inventory");
      Row header = sheet.createRow(0);
      String[] columns = {
        "Direction", "Goods Type", "Quantity", "Origin", "Destination", "Occurred At", "Responsible"
      };
      for (int i = 0; i < columns.length; i++) header.createCell(i).setCellValue(columns[i]);
      int row = 1;
      for (InventoryTransaction tx : list) {
        Row r = sheet.createRow(row++);
        r.createCell(0).setCellValue(tx.getDirection().name());
        r.createCell(1).setCellValue(tx.getGoods().getName());
        r.createCell(2).setCellValue(tx.getQuantity().doubleValue());
        r.createCell(3).setCellValue(locationName(tx.getOriginLocation()));
        r.createCell(4).setCellValue(locationName(tx.getDestinationLocation()));
        r.createCell(5).setCellValue(tx.getOccurredAt().toString());
        r.createCell(6).setCellValue(tx.getResponsible().getUsername());
      }
      for (int i = 0; i < columns.length; i++) sheet.autoSizeColumn(i);
      workbook.write(output);
      return output.toByteArray();
    } catch (IOException e) {
      throw new IllegalStateException("Unable to export inventory Excel file", e);
    }
  }

  private boolean blank(Row row, int col) {
    return row.getCell(col) == null || text(row, col).isBlank();
  }

  private String text(Row row, int col) {
    Cell cell = row.getCell(col, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
    return new DataFormatter().formatCellValue(cell).trim();
  }

  private BigDecimal decimal(Row row, int col) {
    return new BigDecimal(text(row, col));
  }

  private LocalDateTime dateTime(Row row, int col) {
    String v = text(row, col);
    return LocalDateTime.parse(v);
  }

  private String locationName(Location location) {
    return location == null ? "" : location.getLocationName();
  }

  private void validate(InventoryTransaction transaction) {
    if (transaction.getQuantity().signum() <= 0) {
      throw new IllegalArgumentException("Quantity must be greater than zero");
    }
  }
}
