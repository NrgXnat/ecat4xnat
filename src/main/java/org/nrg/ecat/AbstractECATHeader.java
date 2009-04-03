/**
 * Copyright (c) 2009 Washington University
 */
package org.nrg.ecat;

import java.io.PrintStream;
import java.lang.reflect.Array;
import java.nio.ByteBuffer;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;

import org.apache.log4j.Logger;

/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
abstract class AbstractECATHeader implements ECATHeader {
	private final Logger logger = Logger.getLogger(AbstractECATHeader.class);
	private final ECATHeader.Header type;
	private final SortedMap<ECATVar,Object> values;

	private AbstractECATHeader(final ECATHeader.Header type, SortedMap<ECATVar,Object> v) {
		this.type = type;
		this.values = v;
	}

	AbstractECATHeader(final ECATHeader template) {
		this(template.getType(), new TreeMap<ECATVar,Object>(template.getValues()));
	}

	AbstractECATHeader(final ECATHeader.Header type) {
		this(type, new TreeMap<ECATVar,Object>());
	}

	/*
	 * (non-Javadoc)
	 * @see org.nrg.ecat.ECATHeader#getType()
	 */
	public final ECATHeader.Header getType() { return type; }

	/*
	 * (non-Javadoc)
	 * @see org.nrg.ecat.ECATHeader#read(java.nio.ByteBuffer, java.util.Collection)
	 */
	public final void read(final ByteBuffer bbuf, final Collection<ECATVar> vars) {
		for (final ECATVar v : new TreeSet<ECATVar>(vars)) {
			if (type.equals(v.header)) {
				set(v, v.getValue(bbuf));
			}
		}
	}

	/*
	 * (non-Javadoc)
	 * @see org.nrg.ecat.ECATHeader#set(org.nrg.ecat.ECATVar, java.lang.Object)
	 */
	public final Object set(final ECATVar var, Object value) {
		if (type.equals(var.header)) {
			return values.put(var, value);
		} else {
			logger.warn("Tried to set mismatched ECAT variable " + var + " in header " + this);
			return null;
		}
	}

	/**
	 * Add only those assignments appropriate to this header
	 * @see org.nrg.ecat.ECATHeader#add(...)
	 * @param assignments
	 */
	public void add(final Map<ECATVar,?> assignments) {
		for (final Map.Entry<ECATVar,?> me : assignments.entrySet()) {
			if (type.equals(me.getKey().header)) {
				values.put(me.getKey(), me.getValue());
			}
		}
	}

	/*
	 * (non-Javadoc)
	 * @see org.nrg.ecat.ECATHeader#get(org.nrg.ecat.ECATVar)
	 */
	public Object get(final ECATVar var) {
		return values.get(var);
	}

	/*
	 * (non-Javadoc)
	 * @see org.nrg.ecat.ECATHeader#getValues()
	 */
	public SortedMap<ECATVar,?> getValues() {
		return Collections.unmodifiableSortedMap(values);
	}

	private static final String attrFormat = "<var name=\"%1$s\" offset=\"%2$d\" type=\"%3$s\"%4$s>%5$s</var>";
	private static final String arrayFormat = "<v>%2$s</v>";
	private static final Map<String,String> types = new HashMap<String,String>();
	static {
		types.put("java.lang.String","xs:string");
		types.put("java.lang.Integer","xs:integer");
		types.put("int","xs:integer");
		types.put("java.lang.Short","xs:short");
		types.put("short","xs:short");
		types.put("java.lang.Float", "xs:float");
		types.put("float","xs:float");
	}

	/**
	 * Emit any text needed to start the XML representation of this header.
	 * @param out
	 */
	protected void startXML(final PrintStream out) { }

	/**
	 * Emit any text needed to end the XML representation of this header.
	 * @param out
	 */
	protected void endXML(final PrintStream out) { }

	/*
	 * (non-Javadoc)
	 * @see org.nrg.ecat.ECATHeader#emitXML(java.io.PrintWriter)
	 */
	public final void emitXML(final PrintStream out) {
		startXML(out);
		for (final Map.Entry<ECATVar,?> e : values.entrySet()) {
			final ECATVar v = e.getKey();
			final Object val = e.getValue();
			final Class<?> c = val.getClass();
			if (c.isArray()) {
				final StringBuilder sb = new StringBuilder();
				final int length = Array.getLength(val);
				for (int i = 0; i < length; i++) {
					sb.append(String.format(arrayFormat, i, Array.get(val, i)));
				}
				out.println(String.format(attrFormat, v.name, v.offset,
						types.get(c.getComponentType().getName()),
						" count=\"" + length + "\"", sb.toString()));
			} else {
				out.println(String.format(attrFormat, v.name, v.offset,
						types.get(c.getName()), "", val));
			}
		}
		endXML(out);
	}
}
