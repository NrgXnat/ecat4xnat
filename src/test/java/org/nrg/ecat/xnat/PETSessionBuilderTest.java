/*
 * ecat4xnat: org.nrg.ecat.xnat.PETSessionBuilderTest
 * XNAT http://www.xnat.org
 * Copyright (c) 2025, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.ecat.xnat;

import org.junit.Test;
import org.nrg.ecat.FileSet;
import org.nrg.ecat.Variable;
import org.nrg.session.SessionBuilder.NoUniqueSessionException;
import org.nrg.xdat.bean.XnatImagesessiondataBean;

import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.util.Set;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PETSessionBuilderTest {
    @Test
    public void testRequiredECATVars() {
        final Set<Variable> required = PETSessionBuilder.getRequiredECATVars();

        assertNotNull(required);
        assertTrue(required.contains(Variable.ACQUISITION_TYPE));
        assertTrue(required.contains(Variable.DOSE_START_TIME));
    }

    @Test
    public void testEmptyFileSet() throws IOException, NoUniqueSessionException {
        final File tempDir = createTempDirectory();
        final FileSet emptyFileSet = new FileSet(tempDir, PETSessionBuilder.getRequiredECATVars());

        final StringWriter writer = new StringWriter();
        final PETSessionBuilder builder = new PETSessionBuilder(emptyFileSet, writer, "TestProject");

        final XnatImagesessiondataBean result = builder.call();
        assertNull(result);

        tempDir.delete();
    }

    @Test
    public void testBuilderSetters() {
        final File tempDir = createTempDirectory();
        final FileSet fileSet = new FileSet(tempDir, PETSessionBuilder.getRequiredECATVars());

        final StringWriter writer = new StringWriter();
        final PETSessionBuilder builder = new PETSessionBuilder(fileSet, writer, "TestProject");

        final PETSessionBuilder result = builder
            .setSessionLabel("SESSION_001")
            .setSubject("SUBJ_001")
            .setTimezone("America/Chicago");

        assertNotNull(result);
        assertTrue(result instanceof PETSessionBuilder);

        tempDir.delete();
    }

    @Test
    public void testGetSessionInfo() {
        final File tempDir = createTempDirectory();
        final FileSet emptyFileSet = new FileSet(tempDir, PETSessionBuilder.getRequiredECATVars());

        final StringWriter writer = new StringWriter();
        final PETSessionBuilder builder = new PETSessionBuilder(emptyFileSet, writer, "TestProject");

        final String info = builder.getSessionInfo();
        assertNotNull(info);
        assertTrue(info.contains("scans"));
        assertTrue(info.contains("files"));

        tempDir.delete();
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
