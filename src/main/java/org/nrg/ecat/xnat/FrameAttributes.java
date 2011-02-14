/**
 * Copyright (c) 2007,2011 Washington University
 */
package org.nrg.ecat.xnat;

import org.nrg.attr.AttrDefs;
import org.nrg.ecat.AttrDefSet;
import org.nrg.ecat.Variable;

/**
 * petScanData/parameters/frames/frame attributes
 * @author Kevin A. Archie <karchie@wustl.edu>
 *
 */
final class FrameAttributes {
	private FrameAttributes() {}	// no instantiation

	static public AttrDefs<Variable,Object> get() { return s; }

	static final private AttrDefSet s = new AttrDefSet();

	static {
		s.add("number");	// incrementing number, filled in by session builder
		s.add("starttime", Variable.FRAME_START_TIME);
		s.add("length", Variable.FRAME_DURATION);
		s.add("units", "sec");	// session builder converts from msec
	}
}
