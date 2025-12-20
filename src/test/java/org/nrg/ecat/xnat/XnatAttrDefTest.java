/*
 * ecat4xnat: org.nrg.ecat.xnat.XnatAttrDefTest
 * XNAT http://www.xnat.org
 * Copyright (c) 2025, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.ecat.xnat;

import org.junit.Test;
import org.nrg.attr.ExtAttrException;
import org.nrg.attr.ExtAttrValue;
import org.nrg.attr.NoUniqueValueException;
import org.nrg.ecat.Variable;

import java.util.Date;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class XnatAttrDefTest {
    @Test
    public void testArrayElementConversion() throws ExtAttrException {
        final XnatAttrDef.ArrayElement attr = new XnatAttrDef.ArrayElement(
            "testAttr", Variable.BED_POSITION, 0);

        final Map<Variable, Object> data = Map.of(
            Variable.BED_POSITION, new float[]{1.5f, 2.5f, 3.5f}
        );

        final String result = attr.accumulate(null, data);
        assertEquals("1.5", result);
    }

    @Test
    public void testDateConversion() throws ExtAttrException {
        final XnatAttrDef.Date dateAttr = new XnatAttrDef.Date("date", Variable.SCAN_START_TIME);

        final Date testDate = new Date(1609459200000L); // 2021-01-01 00:00:00 UTC
        final Stream<ExtAttrValue> result = dateAttr.apply(testDate);

        final String dateString = result.findFirst().get().getText();
        assertTrue(dateString.matches("\\d{4}-\\d{2}-\\d{2}"));
    }

    @Test
    public void testWordSanitization() throws ExtAttrException {
        final XnatAttrDef.Word word = new XnatAttrDef.Word("word", Variable.PATIENT_NAME);

        final String input = "Patient-Name/With$Special!Chars";
        final Stream<ExtAttrValue> result = word.apply(input);

        final String sanitized = result.findFirst().get().getText();
        assertEquals("Patient_Name_With_Special_Chars", sanitized);
        assertFalse(sanitized.matches(".*[^\\w].*"));
    }

    @Test(expected = NoUniqueValueException.class)
    public void testNoUniqueValueExceptionOnConflict() throws ExtAttrException {
        final XnatAttrDef.ArrayElement attr = new XnatAttrDef.ArrayElement(
            "test", Variable.BED_POSITION, 0);

        attr.combine("value1", "value2");
    }

    @Test(expected = NoUniqueValueException.class)
    public void testNoUniqueValueExceptionOnMissingValue() throws ExtAttrException {
        final XnatAttrDef.ArrayElement attr = new XnatAttrDef.ArrayElement(
            "test", Variable.BED_POSITION, 0);

        final Map<Variable, Object> emptyData = Map.of();

        attr.accumulate(null, emptyData);
    }

    @Test
    public void testArrayElementCombineWithNullFirst() throws ExtAttrException {
        final XnatAttrDef.ArrayElement attr = new XnatAttrDef.ArrayElement(
            "test", Variable.BED_POSITION, 0);

        final String result = attr.combine(null, "value2");
        assertEquals("value2", result);
    }

    @Test
    public void testArrayElementCombineWithNullSecond() throws ExtAttrException {
        final XnatAttrDef.ArrayElement attr = new XnatAttrDef.ArrayElement(
            "test", Variable.BED_POSITION, 0);

        final String result = attr.combine("value1", null);
        assertEquals("value1", result);
    }

    @Test
    public void testArrayElementCombineWithEqualValues() throws ExtAttrException {
        final XnatAttrDef.ArrayElement attr = new XnatAttrDef.ArrayElement(
            "test", Variable.BED_POSITION, 0);

        final String result = attr.combine("value", "value");
        assertEquals("value", result);
    }

    @Test
    public void testConstantAttrDef() throws ExtAttrException {
        final XnatAttrDef.Constant constant = new XnatAttrDef.Constant("modality", "PET");

        final Stream<ExtAttrValue> result = constant.apply(null);

        final String value = result.findFirst().get().getText();
        assertEquals("PET", value);
    }

    @Test
    public void testEmptyAttrDef() throws ExtAttrException {
        final XnatAttrDef.Empty empty = new XnatAttrDef.Empty("placeholder");

        final Stream<ExtAttrValue> result = empty.apply(null);
        final ExtAttrValue value = result.findFirst().orElse(null);

        assertNotNull(value);
        assertEquals("placeholder", value.getName());
        assertNull(value.getText());
    }
}
