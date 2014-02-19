/*
 * org.nrg.ecat.SubheaderFactory
 * XNAT http://www.xnat.org
 * Copyright (c) 2014, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 *
 * Last modified 7/1/13 5:02 PM
 */
package org.nrg.ecat;

interface SubheaderFactory {
	public Header create(final int fileType);
}
