package com.viaversion.viafabricplus.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ServerEndpointTest {

	@Test
	void parsesHostPortAndIpv6Addresses() {
		final ServerEndpoint plain = ServerEndpoint.parse("example.org");
		assertEquals("example.org", plain.host());
		assertEquals(25565, plain.port());
		assertEquals("example.org", plain.label());

		final ServerEndpoint custom = ServerEndpoint.parse("play.example.org:25570");
		assertEquals("play.example.org", custom.host());
		assertEquals(25570, custom.port());
		assertEquals("play.example.org:25570", custom.label());

		final ServerEndpoint bracketed = ServerEndpoint.parse("[2001:db8::1]:25566");
		assertEquals("2001:db8::1", bracketed.host());
		assertEquals(25566, bracketed.port());
		assertEquals("[2001:db8::1]:25566", bracketed.label());

		final ServerEndpoint bareIpv6 = ServerEndpoint.parse("2001:db8::1");
		assertEquals("2001:db8::1", bareIpv6.host());
		assertEquals(25565, bareIpv6.port());
	}

	@Test
	void toleratesInvalidPortsAndSpaces() {
		assertEquals(25565, ServerEndpoint.parse("example.org:notaport").port());
		assertEquals(25565, ServerEndpoint.parse("example.org:99999").port());
		assertEquals(25565, ServerEndpoint.parse("example.org:0").port());
		assertEquals("example.org", ServerEndpoint.parse("  example.org:25570  ").host());
		assertEquals("", ServerEndpoint.parse(null).host());
	}
}
