/*
 * ecat4xnat: org.nrg.ecat.AttrAdapterTest
 * XNAT http://www.xnat.org
 * Copyright (c) 2025, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.ecat;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AttrAdapterTest {
    @Test
    public void testEmptyAttributeRequest() {
        final AttrAdapter adapter = new AttrAdapter(createMockFileSet());

        final Stream<Map<Variable, Object>> results =
            adapter.getUniqueCombinationsGivenValues(Map.of(), Set.of());

        assertTrue(results.toList().isEmpty());
    }

    @Test
    public void testGetUniqueCombinationsWithEmptyConstraints() {
        final AttrAdapter adapter = new AttrAdapter(createMockFileSet());

        final Collection<Variable> requestedAttrs = Set.of(Variable.PATIENT_NAME);

        final Stream<Map<Variable, Object>> results =
            adapter.getUniqueCombinationsGivenValues(Map.of(), requestedAttrs);

        assertTrue(results.toList().isEmpty());
    }

    @Test
    public void testGetUniqueCombinationsFiltersCorrectly() {
        final AttrAdapter adapter = new AttrAdapter(createMockFileSet());

        final Map<Variable, Object> constraints = Map.of(
            Variable.PATIENT_NAME, "TestPatient"
        );

        final Collection<Variable> requestedAttrs = Set.of(Variable.STUDY_TYPE);

        final Stream<Map<Variable, Object>> results =
            adapter.getUniqueCombinationsGivenValues(constraints, requestedAttrs);

        results.forEach(map -> {
            assertTrue(map.containsKey(Variable.STUDY_TYPE));
            assertFalse(map.containsKey(Variable.PATIENT_NAME));
        });
    }

    private FileSet createMockFileSet() {
        final File tempDir = createTempDirectory();
        return new FileSet(tempDir, Set.of(Variable.PATIENT_NAME, Variable.STUDY_TYPE));
    }

    private File createTempDirectory() {
        try {
            final File temp = File.createTempFile("ecat-test-", "");
            temp.delete();
            temp.mkdir();
            temp.deleteOnExit();
            return temp;
        } catch (IOException e) {
            throw new RuntimeException("Failed to create temp directory", e);
        }
    }
}
