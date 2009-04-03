/**
 * Copyright (c) 2006-2009 Washington University
 */
package org.nrg.ecat;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.LinkedList;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.Queue;

import org.apache.log4j.BasicConfigurator;


/**
 * Representation of a single ECAT matrix data file
 * Natural ordering is by scan start time
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public class ECATFile implements Comparable<ECATFile> {
	private static final long RECORD_SIZE = 512L;
	private static final int MAIN_HDR_RECORD = 1;
	private static final int FIRST_DIR_RECORD = 2;
	private static final int FILE_TYPE_OFFSET = 50;     // main header variable FILE_TYPE

	private static final SubheaderFactory subheaderFactory = StaticSubheaderFactory.getInstance();
	
	private final File file;
	private final MainHeader mainHeader;
	private final List<ECATHeader> subheaders;

	public ECATFile(final File file, final Collection<ECATVar> vars) throws IOException {
		this.file = file;

		mainHeader = new MainHeader();
		vars.add(ECATVar.SCAN_START_TIME);
		vars.add(ECATVar.ACQUISITION_TYPE);

		subheaders = new ArrayList<ECATHeader>();

		final FileInputStream fin = new FileInputStream(file);
		try {
			final FileChannel fc = fin.getChannel();

			// Read the main header.
			final MappedByteBuffer bbuf = fc.map(FileChannel.MapMode.READ_ONLY,
					(MAIN_HDR_RECORD-1)*RECORD_SIZE, RECORD_SIZE);

			mainHeader.read(bbuf, vars);

			final int fileType = bbuf.getShort(FILE_TYPE_OFFSET);

			// Walk the directory(ies) to build a list of subheaders
			final Queue<Integer> directories = new LinkedList<Integer>();
			directories.add(FIRST_DIR_RECORD);
			final List<Integer> subhis = new ArrayList<Integer>();
			for (Integer dirrec = directories.poll(); dirrec != null; dirrec = directories.poll()) {
				final MappedByteBuffer dbbuf = fc.map(FileChannel.MapMode.READ_ONLY,
						(dirrec-1)*RECORD_SIZE, RECORD_SIZE);

				// First examine the directory info to see if this record points
				// to another directory.
				dbbuf.getInt();  // # of entries free
				final int nextDirRecord = dbbuf.getInt();
				dbbuf.getInt(); // previous directory record
				final int nEntriesUsed = dbbuf.getInt();

				if (nextDirRecord != FIRST_DIR_RECORD) {
					directories.add(nextDirRecord);
				}

				// Now add all referred subheaders to the list.
				for (int i = 0; i < nEntriesUsed; i++) {
					dbbuf.getInt();          // ID
					final int subhi = dbbuf.getInt();
					dbbuf.getInt(); // last data record
					final int status = dbbuf.getInt();
					if (status == 1) {
						subhis.add(subhi);
					}
				}
			}

			// Now read each subheader to extract variables.
			for (final int subhi : subhis) {
				final MappedByteBuffer shbbuf = fc.map(FileChannel.MapMode.READ_ONLY,
						(subhi-1)*RECORD_SIZE, RECORD_SIZE);
				final ECATHeader subheader = subheaderFactory.create(fileType);
				subheader.read(shbbuf, vars);
				subheaders.add(subheader);
			}
			fc.close();

		} finally {
			fin.close();
		}
	}


	public Date getScanStartTime() {
		return (Date)mainHeader.get(ECATVar.SCAN_START_TIME);
	}
	
	public Date getDoseStartTime() {
		return (Date)mainHeader.get(ECATVar.DOSE_START_TIME);
	}
	
	public ECATVar.AcquisitionType getAcquisitionType() {
		return ECATVar.AcquisitionType.getInstance((Short)mainHeader.get(ECATVar.ACQUISITION_TYPE));
	}

	public File getFile() { return file; }

	public int compareTo(final ECATFile other) {
		return this.getScanStartTime().compareTo(other.getScanStartTime());
	}


	/**
	 * @return List of all variable value combinations in the file
	 */
	public List<SortedMap<ECATVar,?>> getScanValues() {
		final List<SortedMap<ECATVar,?>> values = new ArrayList<SortedMap<ECATVar,?>>();
		for (final ECATHeader subh : subheaders) {
			final SortedMap<ECATVar,Object> v = new TreeMap<ECATVar,Object>(mainHeader.getValues());
			v.putAll(subh.getValues());
			values.add(v);
		}
		return values;
	}

	/**
	 * @return List of all subheaders in the file
	 */
	public List<ECATHeader> getSubheaders() {
		return new ArrayList<ECATHeader>(subheaders);
	}

	private static final String XML_HEADER = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>";


	public static void main(final String[] args) throws IOException {
		BasicConfigurator.configure();
		System.out.println(XML_HEADER);
		for (final String arg : args) {
			final ECATFile ef = new ECATFile(new File(arg), ECATVar.getVars());

			System.out.println(String.format("<ecatfile xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" name=\"%1$s\">", arg));
			ef.mainHeader.emitXML(System.out);
			for (final ECATHeader header : ef.getSubheaders()) {
				header.emitXML(System.out);
			}

			System.out.println("</ecatfile>");
		}
	}
}
