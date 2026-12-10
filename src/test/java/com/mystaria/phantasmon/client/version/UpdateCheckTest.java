package com.mystaria.phantasmon.client.version;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UpdateCheckTest {

	private static final String RELEASE = "{\"tag_name\": \"v0.10.0\", \"name\": \"Phantasmon\"}";

	@Test
	void aNewerReleaseIsReportedWithoutItsV() {
		assertEquals("0.10.0", UpdateCheck.newerRelease(RELEASE, "0.2.25"));
	}

	@Test
	void theSameOrAnOlderReleaseIsNot() {
		assertNull(UpdateCheck.newerRelease(RELEASE, "0.10.0"));
		assertNull(UpdateCheck.newerRelease(RELEASE, "0.10.3"));
		assertNull(UpdateCheck.newerRelease(RELEASE, "1.0.0"));
	}
}
