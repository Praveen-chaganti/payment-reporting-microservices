package com.bank.intake.service;
import org.springframework.stereotype.Service;
import java.security.MessageDigest;
@Service
public class ChecksumService {
  public String sha256(byte[] bytes) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
      StringBuilder sb = new StringBuilder();
      for (byte b : digest) sb.append(String.format("%02x", b));
      return sb.toString();
    } catch (Exception e) { throw new RuntimeException(e); }
  }
}
