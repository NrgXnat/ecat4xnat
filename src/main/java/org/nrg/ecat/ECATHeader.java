/**
 * Copyright (c) 2009 Washington University
 */
package org.nrg.ecat;

import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.util.Collection;
import java.util.Map;
import java.util.SortedMap;

/**
 * 
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public interface ECATHeader {
	public static enum Header { MAIN, IMAGE };
	
	public Header getType();
	
	public Object set(ECATVar var, Object value);
	
	public void read(ByteBuffer b, Collection<ECATVar> vars);
	
	public void add(Map<ECATVar,?> vars);
	
	public Object get(ECATVar var);
	
	public SortedMap<ECATVar,?> getValues();
	
	/**
	 * Generates a simple XML representation of the header contents
	 * @param out
	 */
	public void emitXML(PrintStream out);
}
