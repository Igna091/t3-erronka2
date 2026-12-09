package com.app.damnvulnerablebank;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class TransportPolicyTest {
    @Test
    public void acceptsOnlyHttpsOrigins() {
        assertEquals("https://bank.example:3000", BankApi.secureOrigin("https://bank.example:3000/"));
        assertEquals("https://[::1]:3000", BankApi.secureOrigin("https://[::1]:3000/"));
        for (String invalid : new String[] {
                "", "http://bank.example", "https://bank.example/path", "https://user@bank.example",
                "https://bank.example?setting=1", "https://bank.example#fragment", "https://bank.example:70000"
        }) {
            assertNull(invalid, BankApi.secureOrigin(invalid));
        }
    }
}
