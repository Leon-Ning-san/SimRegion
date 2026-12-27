package dev.simregion.app.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

import org.junit.Test;

import dev.simregion.app.core.compat.CountryOverrideCoordinator;
import dev.simregion.app.core.data.GlobalMccTable;

public class GlobalMccAndRestoreTest {
    @Test
    public void acceptsOnlyTwoAsciiLettersForIso() {
        assertEquals("jp", CountryOverrideCoordinator.requireIso(" JP "));
        assertEquals("sg", CountryOverrideCoordinator.requireIso("sg"));
        for (String invalid : new String[]{"", " ", "J", "JPN", "J1", "中国", "../jp", "j\np"}) {
            try {
                CountryOverrideCoordinator.requireIso(invalid);
                fail("Accepted invalid ISO: " + invalid);
            } catch (IllegalArgumentException expected) {
                // expected
            }
        }
    }

    @Test
    public void validatesFiveOrSixDigitOperatorNumeric() {
        assertEquals("46000", CountryOverrideCoordinator.requireNumeric("46000"));
        assertEquals("311480", CountryOverrideCoordinator.requireNumeric("311480"));
        for (String invalid : new String[]{"", "460", "4600", "46000x", "4600001"}) {
            try {
                CountryOverrideCoordinator.requireNumeric(invalid);
                fail("Accepted invalid operator numeric: " + invalid);
            } catch (IllegalStateException expected) {
                // expected
            }
        }
    }

    @Test
    public void unambiguousGlobalMccsResolveToPhysicalCountryEvenWhenSpoofed() {
        assertEquals("cn", CountryOverrideCoordinator.resolveRestoreIso("46011", "jp"));
        assertEquals("cn", CountryOverrideCoordinator.resolveRestoreIso("46015", null));
        assertEquals("jp", CountryOverrideCoordinator.resolveRestoreIso("44010", "us"));
        assertEquals("kr", CountryOverrideCoordinator.resolveRestoreIso("45005", null));
        assertEquals("sg", CountryOverrideCoordinator.resolveRestoreIso("52501", "cn"));
        assertEquals("de", CountryOverrideCoordinator.resolveRestoreIso("26201", null));
        assertEquals("us", CountryOverrideCoordinator.resolveRestoreIso("311480", "jp"));
        assertEquals("hk", CountryOverrideCoordinator.resolveRestoreIso("45400", null));
        assertEquals("tw", CountryOverrideCoordinator.resolveRestoreIso("46692", null));
    }

    @Test
    public void multiTerritoryOrUnknownMccsRelyStrictlyOnSavedSnapshot() {
        // 310 (US + territories) and 234 (UK + Crown Dependencies) must never guess without a snapshot.
        assertNull(GlobalMccTable.strictCountryIsoForOperator("310260"));
        assertNull(GlobalMccTable.strictCountryIsoForOperator("23415"));
        assertNull(CountryOverrideCoordinator.resolveRestoreIso("310260", null));
        assertNull(CountryOverrideCoordinator.resolveRestoreIso("23415", null));
        assertEquals("us", CountryOverrideCoordinator.resolveRestoreIso("310260", "US"));
        assertEquals("gb", CountryOverrideCoordinator.resolveRestoreIso("23415", "GB"));
        // International / unlisted MCC 901
        assertNull(CountryOverrideCoordinator.resolveRestoreIso("90101", null));
        assertEquals("ch", CountryOverrideCoordinator.resolveRestoreIso("90101", "ch"));
    }
}
