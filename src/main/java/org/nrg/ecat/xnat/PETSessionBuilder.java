/**
 * Copyright (c) 2006-2008 Washington University
 */
package org.nrg.ecat.xnat;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;

import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.HashSet;
import java.util.TreeSet;

import java.text.SimpleDateFormat;

import org.apache.log4j.BasicConfigurator;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;

import org.nrg.attr.ExtAttrException;
import org.nrg.attr.Utils;
import org.nrg.attr.ConversionFailureException;
import org.nrg.attr.ExtAttrValue;
import org.nrg.attr.NoUniqueValueException;
import org.nrg.attr.Utils.NotRootDir;

import org.nrg.session.SessionBuilder;
import org.nrg.ulog.FileMicroLogFactory;
import org.nrg.ulog.MicroLog;
import org.nrg.ulog.MicroLogFactory;
import org.nrg.ulog.SubMicroLog;

import org.nrg.xdat.bean.XnatImageresourceBean;
import org.nrg.xdat.bean.XnatImagesessiondataBean;
import org.nrg.xdat.bean.XnatPetscandataBean;
import org.nrg.xdat.bean.XnatPetscandataFrameBean;
import org.nrg.xdat.bean.XnatPetsessiondataBean;

import org.nrg.ecat.AttrAdapter;
import org.nrg.ecat.ECATFile;
import org.nrg.ecat.ECATSet;
import org.nrg.ecat.ECATVar;

/**
 * Builds a petSessionData document from a set of ECAT files
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public final class PETSessionBuilder extends SessionBuilder {
  private final static String NOTE_SEPARATOR = System.getProperty("line.separator");

  private final Logger logger = Logger.getLogger(PETSessionBuilder.class);
  private final MicroLogFactory logWriterFactory;

  private final ECATSet es;

  /**
   * @param ecatdir Directory containing ECAT files
   * @param writer Where the session XML will be written
   * @param project Name of the project
   */
  public PETSessionBuilder(final File ecatdir, final Writer writer, final String project) {
    super(ecatdir.getPath(), writer);

    // Read all the requested header information at once.
    final Set<ECATVar> vars = new HashSet<ECATVar>(PETSessionAttributes.get().getNativeAttrs());
    vars.addAll(PETScanAttributes.get().getNativeAttrs());
    vars.addAll(ImageResourceAttributes.get().getNativeAttrs());
    vars.add(ECATVar.ACQUISITION_TYPE);
    vars.add(ECATVar.DOSE_START_TIME);	// we use this explicitly
    es = new ECATSet(ecatdir, vars);

    this.logWriterFactory = new FileMicroLogFactory(ecatdir);
  }

  @SuppressWarnings("unchecked")
  @Override
  protected XnatImagesessiondataBean build() throws IOException,MultipleSessionException {
    final File[] files = es.getFiles();
    if (files.length == 0) return null;

    final Collection<Map<ECATVar,Object>>[] vals = es.getScans();

    final Map<ECATVar.AcquisitionType,Date> doseStartTimes = new HashMap<ECATVar.AcquisitionType,Date>();

    // Extract the earliest date; we'll use this as the session date/time
    // Also extract dose start times for each acquisition type.
    Date studyDate = null;
    for (int i = 0; i < vals.length; i++) {
      for (final Map<ECATVar,Object> m : vals[i]) {
        final Date date = (Date)m.get(ECATVar.SCAN_START_TIME);
        if (null == studyDate || date.before(studyDate)) studyDate = date;
        final ECATVar.AcquisitionType type = ECATVar.AcquisitionType.getInstance((Short)m.get(ECATVar.ACQUISITION_TYPE));
        if (doseStartTimes.containsKey(type)) {
          logger.warn("Multiple dose start times for acquisition type " + type);
        }
        doseStartTimes.put(type, (Date)m.get(ECATVar.DOSE_START_TIME));
      }
    }

    final MicroLog sessionLog = logWriterFactory.getLog("ecattoxnat.log");
    try {
      final Set<String> badSessionAttrs = new HashSet<String>();

      final AttrAdapter sessionAttrs = new AttrAdapter(vals);
      sessionAttrs.add(PETSessionAttributes.get());
      List<ExtAttrValue> sessionValues = null;
      for (boolean resolved = false; !resolved; ) {
        try {
          sessionValues = sessionAttrs.getValues();
          resolved = true;
        } catch (NoUniqueValueException e) {
          if ("ID".equals(e.getAttribute())) {     // Session ID must be unique
            throw new MultipleSessionException(e.getValues());
          }
          report(e, sessionAttrs, badSessionAttrs, sessionLog);
        } catch (ConversionFailureException e) {
          report(e, sessionAttrs, badSessionAttrs, sessionLog);
        } catch (ExtAttrException e) {
          throw new RuntimeException(e);  // this shouldn't happen
        }
      }
      assert sessionValues != null;

      /*
       * Some attributes need extra processing:
       * Some are not directly derived from ECAT variables,
       * while others are attributes of the PETSessionData rather than elements.
       * I use XnatAttrDef.Empty attributes, rather than just adding the elements separately,
       * so we can specify the element order in the same place we defined them.
       */
      final XnatPetsessiondataBean session = new XnatPetsessiondataBean();
      for (final ExtAttrValue val : setValues(session, sessionValues, "prearchivePath", "date", "time", "tracer")) {
        final String name = val.getName();
        if ("prearchivePath".equals(name)) {
          session.setPrearchivepath(es.getRoot().getCanonicalPath());
        } else if ("date".equals(name)) {
          session.setDate(studyDate);
        } else if ("time".equals(name)) {
          final SimpleDateFormat timef = new SimpleDateFormat("HH:mm:ss");
          session.setTime(timef.format(studyDate));
        } else if ("tracer".equals(name)) {
          if (doseStartTimes.containsKey(ECATVar.AcquisitionType.DYNAMIC_EMISSION))
            session.setTracer_starttime(doseStartTimes.get(ECATVar.AcquisitionType.DYNAMIC_EMISSION));
          if (doseStartTimes.containsKey(ECATVar.AcquisitionType.TRANSMISSION))
            session.setTracer_transmissions_starttime(doseStartTimes.get(ECATVar.AcquisitionType.TRANSMISSION));
        }
      }

      // scans: each element returned from the ECATSet is one scan
      assert vals.length == files.length;
      for (int filei = 0; filei < files.length; filei++) {
        final AttrAdapter scanAttrs = new AttrAdapter(new Collection[]{vals[filei]});

        scanAttrs.add(PETScanAttributes.get());

        final XnatPetscandataBean scan = new XnatPetscandataBean();

        final MicroLog scanLog = new SubMicroLog(sessionLog);
        try {
          final Set<String> badScanAttrs = new HashSet<String>();

          List<ExtAttrValue> scanValues = null;
          for (boolean resolved = false; !resolved; ) {
            try {
              scanValues = scanAttrs.getValues();
              resolved = true;
            } catch (NoUniqueValueException e) {
              report(e, scanAttrs, badScanAttrs, scanLog);
            } catch (ConversionFailureException e) {
              report(e, scanAttrs, badScanAttrs, scanLog);
            } catch (ExtAttrException e) {
              throw new RuntimeException(e);
            }
          }
          assert scanValues != null;

          // As with the session, some attributes need a little extra handling.
          for (final ExtAttrValue val : setValues(scan, scanValues, "ID", "frames")) {
            final String name = val.getName();
            if ("ID".equals(name)) {
              scan.setId(String.valueOf(filei+1));
            } else if ("frames".equals(name)) {
              // frames is hierarchical and requires all sorts of special processing.
              final ECATFile ecat = new ECATFile(files[filei], FrameAttributes.get().getNativeAttrs());
              int framei = 0;
              for (final Map<ECATVar,Object> framev : ecat.getFrames()) {
                final XnatPetscandataFrameBean frame = new XnatPetscandataFrameBean();
                frame.setNumber(val.getText());

                final AttrAdapter frameAttrs = new AttrAdapter(new Collection[]{Arrays.asList(new Map[]{framev})},
                    FrameAttributes.get());

                final Set<String> badFrameAttrs = new HashSet<String>();

                List<ExtAttrValue> frameValues = null;
                for (boolean resolved = false; !resolved; ) {
                  try {
                    frameValues = frameAttrs.getValues();
                    resolved = true;
                  } catch (NoUniqueValueException e) {
                    report(e, frameAttrs, badFrameAttrs, scanLog);
                  } catch (ConversionFailureException e) {
                    report(e, frameAttrs, badFrameAttrs, scanLog);
                  } catch (ExtAttrException e) {
                    throw new RuntimeException(e);
                  }
                }
                assert frameValues != null;

                framei++;

                for (final ExtAttrValue frameVal : setValues(frame, frameValues, "number", "starttime", "length")) {
                  final String aname = frameVal.getName();
                  if ("number".equals(aname)) {
                    frame.setNumber(framei);
                  } else {
                    // Time variables need conversion from ms to s
                    final double t = Double.valueOf(frameVal.getText())/1000;
                    if ("starttime".equals(aname))
                      frame.setStarttime(t);
                    else if ("length".equals(aname))
                      frame.setLength(t);
                    else
                      throw new AssertionError("unknown frame field: " + aname);
                  }
                }

                scan.addParameters_frames_frame(frame);
              }
            }
          }


          final Set<String> badImageAttrs = new HashSet<String>();

          final AttrAdapter imageAttrs = new AttrAdapter(new Collection[]{vals[filei]});
          imageAttrs.add(ImageResourceAttributes.get());

          List<ExtAttrValue> imageValues = null;
          for (boolean resolved = false; !resolved; ) {
            try {
              imageValues = imageAttrs.getValues();
              resolved = true;
            } catch (NoUniqueValueException e) {
              report(e, imageAttrs, badImageAttrs, scanLog);
            } catch (ConversionFailureException e) {
              report(e, imageAttrs, badImageAttrs, scanLog);
            } catch (ExtAttrException e) {
              throw new RuntimeException(e);
            }
          }
          assert imageValues != null;

          final XnatImageresourceBean imageResource = new XnatImageresourceBean();
          for (final ExtAttrValue val : setValues(imageResource, imageValues, "URI")) {
            assert "URI".equals(val.getName());
            try {
              imageResource.setUri(Utils.getRelativeURI(es.getRoot(), files[filei]));
            } catch (NotRootDir e) {
              logger.error("Data file " + files[filei].getPath() + " not contained in " + es.getRoot().getPath());
            }
          }
          scan.addFile(imageResource);

          session.addScans_scan(scan);
        } finally {
          if (scanLog.hasMessages()) {
            scan.setEcatvalidation("errors occurred in processing; see " + sessionLog);
            logger.info("Errors occurred in processing " + es + "; see " + sessionLog);
            scanLog.close();
          }
        }
      }
      return session;
    } finally {
      sessionLog.close();
    }
  }


  private static void report(final ConversionFailureException e,
      final AttrAdapter attrs, final Collection<String> badAttrs, final MicroLog log) {
    final Collection<String> failedAttrs = new TreeSet<String>(Arrays.asList(e.getExtAttrs()));
    for (final String attr : failedAttrs) {
      if (!badAttrs.contains(attr)) {
        try {
          log.log("ECAT variable " + e.getAttr() +
              " has bad value (" + e.getValue() + "); unable to derive attribute(s): " +
              failedAttrs + NOTE_SEPARATOR);
        } catch (IOException e1) {
          Logger.getLogger(PETSessionBuilder.class).error("Unable to write to session log", e1);
        }
        badAttrs.addAll(failedAttrs);
      }
      attrs.remove(e.getExtAttrs());
    }
  }

  private static void report(final NoUniqueValueException e,
      final AttrAdapter attrs, final Collection<String> badAttrs, final MicroLog log) {
    final String attr = e.getAttribute();
    if (!badAttrs.contains(attr)) {
      try {
        log.log("Attribute \"" + attr + "\" has multiple values : " +
            new TreeSet<String>(Arrays.asList(e.getValues())) + NOTE_SEPARATOR);
      } catch (IOException e1) {
        Logger.getLogger(PETSessionBuilder.class).error("Unable to write to session log", e1);
      }
      badAttrs.add(attr);
    }
    attrs.remove(attr);
  }

  /*
   * (non-Javadoc)
   * @see org.nrg.session.SessionBuilder#getSessionInfo()
   */
  public final String getSessionInfo() {
    final StringBuilder sb = new StringBuilder();
    sb.append(es.getScans().length);
    sb.append(" scans in ");
    sb.append(es.getFiles().length);
    sb.append(" files");
    return sb.toString();
  }

  /**
   * @param args roots (directory pathnames) for which XML should be written
   */
  public static void main(String[] args) throws IOException {
    BasicConfigurator.configure();
    Logger.getLogger("org.nrg").setLevel(Level.DEBUG);

    for (int i = 0; i < args.length; i+=2) {
      final File f = new File(args[i]);
      final File out = new File(args[i] + ".xml");
      final SessionBuilder psb = new PETSessionBuilder(f, new FileWriter(out), args[i+1]);
      psb.run();
    }
  }

}
