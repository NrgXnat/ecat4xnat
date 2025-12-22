/*
 * ecat4xnat: org.nrg.ecat.SubheaderFactory
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.ecat;

interface SubheaderFactory {
	/**
	 * Creates a new subheader for the specified ECAT file type.
	 * @param fileType the ECAT file type code
	 * @return a new subheader instance configured for the file type
	 */
	public Header create(final int fileType);
}
