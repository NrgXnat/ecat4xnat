/**
 * Copyright (c) 2009 Washington University
 */
package org.nrg.ecat;

import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;

import org.nrg.ecat.ECATHeader.Header;

/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public class StaticSubheaderFactory implements SubheaderFactory {
	private static final SubheaderFactory factory = new StaticSubheaderFactory();
	
	public static SubheaderFactory getInstance() { return factory; }
	
	private StaticSubheaderFactory() { }
	
	private static final Map<Integer,Header> fileTypes = new HashMap<Integer,Header>();
	static {
		fileTypes.put(6,Header.IMAGE);    // Volume 8
		fileTypes.put(7,Header.IMAGE);    // Volume 16
	}

	private static final class Subheader extends AbstractECATHeader implements ECATHeader {
		Subheader(final int fileType) {
			super(fileTypes.get(fileType));
		}
		
		protected void startXML(final PrintWriter out) {
			out.println(String.format("<subheader type=\"%1$s\">", getType()));
		}
		
		protected void endXML(final PrintWriter out) {
			out.println("</subheader>");
		}
	}
	
	/* (non-Javadoc)
	 * @see org.nrg.ecat.SubheaderFactory#create(int)
	 */
	public ECATHeader create(int fileType) {
		return new Subheader(fileType);
	}
}
