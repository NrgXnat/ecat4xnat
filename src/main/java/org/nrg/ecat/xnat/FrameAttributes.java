/**
 * $Id: FrameAttributes.java,v 1.1 2007/02/07 04:04:18 karchie Exp $
 * Copyright (c) 2007 Washington University
 */
package org.nrg.ecat.xnat;

import org.nrg.attr.ReadableAttrDefSet;
import org.nrg.ecat.AttrDefSet;
import org.nrg.ecat.Variable;

/**
 * petScanData/parameters/frames/frame attributes
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
final class FrameAttributes {
  private FrameAttributes() {}	// no instantiation
  
  static public ReadableAttrDefSet<Variable,Object> get() { return s; }
  
  static final private AttrDefSet s = new AttrDefSet();
  
  static {
    s.add("number");	// incrementing number, filled in by session builder
    s.add("starttime", Variable.FRAME_START_TIME);
    s.add("length", Variable.FRAME_DURATION);
    s.add("units", "sec");	// session builder converts from msec
  }
}
