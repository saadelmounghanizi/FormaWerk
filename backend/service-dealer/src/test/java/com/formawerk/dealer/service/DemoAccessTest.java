package com.formawerk.dealer.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.formawerk.dealer.repository.DealerMapper;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class DemoAccessTest {
  @Test
  void credentialsAreNotPublishedWithoutExplicitDemoMode() {
    assertNotEquals("true", System.getenv("FORMAWERK_DEMO_MODE"));
    var mapper = mock(DealerMapper.class);
    var db = mock(JdbcTemplate.class);
    assertEquals(java.util.List.of(), new Accounts(mapper, db).demoAccounts());
    verifyNoInteractions(mapper, db);
  }
}
