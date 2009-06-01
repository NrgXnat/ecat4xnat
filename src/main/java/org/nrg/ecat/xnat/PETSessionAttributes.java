/**
 * Copyright (c) 2006,2007,2009 Washington University
 */
package org.nrg.ecat.xnat;

import org.nrg.attr.ReadableAttrDefSet;
import org.nrg.ecat.Variable;
import static org.nrg.ecat.Variable.*;
import org.nrg.ecat.AttrDefSet;

/**
 * PETSessionData attributes
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 * @version $Revision: 1.4 $
 */
final class PETSessionAttributes {
  private PETSessionAttributes() {}     // no instantiation
  
  static public ReadableAttrDefSet<Variable,Object> get() { return s; }
  
  static final private AttrDefSet s = new AttrDefSet();
  static {
    // xnat: experimentData
    s.add(new XnatAttrDef.Word("label", PATIENT_ID));
    s.add("date");      // need earliest date: handled explicitly
    s.add("time");      // need earliest time: handled explicitly
    
    // xnat:subjectAssessorData
    s.add(new XnatAttrDef.Word("subject_ID", PATIENT_NAME));

    // xnat:imageSessionData
    s.add(new XnatAttrDef.Constant("modality", "PET"));
    
    // xnat:petSessionData:
    s.add("operator", OPERATOR_NAME);
    s.add("prearchivePath");    // handled explicitly
    s.add("studyType", STUDY_TYPE);
    s.add("patientID", PATIENT_ID);
    s.add("patientName", PATIENT_NAME);
    
    s.add("tracer");	// hierarchical and complicated: handled explicitly
  }
}
