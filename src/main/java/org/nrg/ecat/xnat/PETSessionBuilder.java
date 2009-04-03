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
import org.nrg.ecat.MatrixDataFile;
import org.nrg.ecat.Header;
import org.nrg.ecat.FileSet;
import org.nrg.ecat.Variable;

/**
 * Builds a petSessionData document from a set of ECAT files
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public final class PETSessionBuilder extends SessionBuilder {
	private final static String NOTE_SEPARATOR = System.getProperty("line.separator");

	private static final Set<Variable> requiredVars = new HashSet<Variable>();

	private final Logger logger = Logger.getLogger(PETSessionBuilder.class);
	private final MicroLogFactory logWriterFactory;

	private final FileSet es;

	public PETSessionBuilder(final FileSet es, final Writer writer, final String project) {
		super(es.getRoot().getPath(), writer);
		this.es = es;
		this.logWriterFactory = new FileMicroLogFactory(es.getRoot());
	}
	
	/**
	 * @param ecatdir Directory containing ECAT files
	 * @param writer Where the session XML will be written
	 * @param project Name of the project
	 */
	public PETSessionBuilder(final File ecatdir, final Writer writer, final String project) {
		this(new FileSet(ecatdir, getRequiredECATVars()), writer, project);
	}

	
	public static Set<Variable> getRequiredECATVars() {
		if (requiredVars.isEmpty()) {
			requiredVars.addAll(PETSessionAttributes.get().getNativeAttrs());
			requiredVars.addAll(PETScanAttributes.get().getNativeAttrs());
			requiredVars.addAll(ImageResourceAttributes.get().getNativeAttrs());
			requiredVars.addAll(FrameAttributes.get().getNativeAttrs());
			requiredVars.add(Variable.ACQUISITION_TYPE);
			requiredVars.add(Variable.DOSE_START_TIME);	// we use this explicitly
		}
		return requiredVars;
	}
	
	
	@SuppressWarnings("unchecked")
	@Override
	protected XnatImagesessiondataBean build() throws IOException,MultipleSessionException {
		final List<MatrixDataFile> files = es.getFiles();
		if (files.isEmpty()) {
			return null;
		}

		final Date studyDate = files.get(0).getScanStartTime();

		final Map<Variable.AcquisitionType,Date> doseStartTimes = new HashMap<Variable.AcquisitionType,Date>();

		// Extract dose start times for each acquisition type.
		for (final MatrixDataFile ef : files) {
			final Variable.AcquisitionType type = ef.getAcquisitionType();
			if (doseStartTimes.containsKey(type)) {
				logger.warn("Multiple dose start times for acquisition type " + type);
			} else {
				doseStartTimes.put(type, ef.getDoseStartTime());
			}
		}


		final MicroLog sessionLog = logWriterFactory.getLog("ecattoxnat.log");
		try {
			final Set<String> badSessionAttrs = new HashSet<String>();

			final AttrAdapter sessionAttrs = new AttrAdapter(es);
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
					if (doseStartTimes.containsKey(Variable.AcquisitionType.DYNAMIC_EMISSION))
						session.setTracer_starttime(doseStartTimes.get(Variable.AcquisitionType.DYNAMIC_EMISSION));
					if (doseStartTimes.containsKey(Variable.AcquisitionType.TRANSMISSION))
						session.setTracer_transmissions_starttime(doseStartTimes.get(Variable.AcquisitionType.TRANSMISSION));
				}
			}

			int scani = 0;
			for (final MatrixDataFile ef : files) {
				scani++;
				final AttrAdapter scanAttrs = new AttrAdapter(ef);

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
							scan.setId(String.valueOf(scani));
						} else if ("frames".equals(name)) {

							// frames is hierarchical and requires all sorts of special processing.
							//             final ECATFile ecat = new ECATFile(files[filei], FrameAttributes.get().getNativeAttrs());
							int framei = 0;
							for (final Header framev : ef.getSubheaders()) {
								final XnatPetscandataFrameBean frame = new XnatPetscandataFrameBean();
								frame.setNumber(val.getText());

								final AttrAdapter frameAttrs = new AttrAdapter(framev, FrameAttributes.get());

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
										try {
											final double t = Double.valueOf(frameVal.getText())/1000;
											if ("starttime".equals(aname)) {
												frame.setStarttime(t);
											} else if ("length".equals(aname)) {
												frame.setLength(t);
											} else {
												throw new RuntimeException("unknown frame field: " + aname);
											}
										} catch (NumberFormatException e) {
											throw new RuntimeException("invalid value for " + aname, e);
										}
									}
								}

								scan.addParameters_frames_frame(frame);
							}
						}
					}


					final Set<String> badImageAttrs = new HashSet<String>();

					final AttrAdapter imageAttrs = new AttrAdapter(ef);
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
							imageResource.setUri(Utils.getRelativeURI(es.getRoot(), ef.getFile()));
						} catch (NotRootDir e) {
							logger.error("Data file " + ef.getFile() + " not contained in " + es.getRoot().getPath());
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
		final int n = es.getFiles().size();
		final StringBuilder sb = new StringBuilder();
		sb.append(n).append(" scans in ").append(n).append(" files");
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
