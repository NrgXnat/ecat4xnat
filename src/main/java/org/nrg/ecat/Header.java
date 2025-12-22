/*
 * ecat4xnat: org.nrg.ecat.Header
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.ecat;

import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.util.Collection;
import java.util.Map;
import java.util.SortedMap;

public interface Header {
	enum Type { MAIN, IMAGE }

	/**
	 * Gets the header type (main header or image subheader).
	 * @return the header type
	 */
	Type getType();

	/**
	 * Sets the value for the specified ECAT variable in this header.
	 * @param var the ECAT variable to set
	 * @param value the value to assign
	 * @return the previous value associated with the variable, or null if none
	 */
	Object set(Variable var, Object value);

	/**
	 * Reads the specified ECAT variables from the byte buffer into this header.
	 * @param b byte buffer positioned at the start of the header data
	 * @param vars collection of variables to read from the buffer
	 */
	void read(ByteBuffer b, Collection<Variable> vars);

	/**
	 * Adds all variable assignments from the provided map to this header.
	 * Only assignments appropriate for this header type are added.
	 * @param vars map of variable-to-value assignments
	 */
	void add(Map<Variable, ?> vars);

	/**
	 * Gets the value for the specified ECAT variable from this header.
	 * @param var the ECAT variable to retrieve
	 * @return the value associated with the variable, or null if not set
	 */
	Object get(Variable var);

	/**
	 * Gets all variable values stored in this header.
	 * @return unmodifiable sorted map of all variable-to-value mappings
	 */
	SortedMap<Variable,?> getValues();
	
	/**
	 * Generates a simple XML representation of the header contents
	 * @param out    The stream to write.
	 */
    void emitXML(PrintStream out);
}
