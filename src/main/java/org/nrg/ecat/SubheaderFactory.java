/**
 * Copyright (c) 2009 Washington University
 */
package org.nrg.ecat;

/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
interface SubheaderFactory {
	public ECATHeader create(final int fileType);
}
