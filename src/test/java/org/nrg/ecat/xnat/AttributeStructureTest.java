/*
 * ecat4xnat: org.nrg.ecat.xnat.AttributeStructureTest
 * XNAT http://www.xnat.org
 * Copyright (c) 2025, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.ecat.xnat;

import org.junit.Test;
import org.nrg.attr.AttrDefs;
import org.nrg.ecat.Variable;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

public class AttributeStructureTest {
    @Test
    public void testPETScanAttributesStructure() {
        final AttrDefs<Variable> attrs = PETScanAttributes.get();

        assertNotNull(attrs);
        assertFalse(attrs.getNativeAttrs().isEmpty());
    }

    @Test
    public void testPETSessionAttributesStructure() {
        final AttrDefs<Variable> attrs = PETSessionAttributes.get();

        assertNotNull(attrs);
        assertFalse(attrs.getNativeAttrs().isEmpty());
    }

    @Test
    public void testImageResourceAttributesStructure() {
        final AttrDefs<Variable> attrs = ImageResourceAttributes.get();

        assertNotNull(attrs);
        assertFalse(attrs.getNativeAttrs().isEmpty());
    }

    @Test
    public void testFrameAttributesStructure() {
        final AttrDefs<Variable> attrs = FrameAttributes.get();

        assertNotNull(attrs);
        assertFalse(attrs.getNativeAttrs().isEmpty());
    }
}
