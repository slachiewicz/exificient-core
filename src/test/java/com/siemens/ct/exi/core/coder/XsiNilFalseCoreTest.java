/*
 * Copyright (c) 2026 Siemens AG
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.  IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 *
 */

package com.siemens.ct.exi.core.coder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import junit.framework.TestCase;

import com.siemens.ct.exi.core.Constants;
import com.siemens.ct.exi.core.EXIBodyDecoder;
import com.siemens.ct.exi.core.EXIBodyEncoder;
import com.siemens.ct.exi.core.EXIFactory;
import com.siemens.ct.exi.core.EncodingOptions;
import com.siemens.ct.exi.core.grammars.event.EventType;
import com.siemens.ct.exi.core.helpers.DefaultEXIFactory;
import com.siemens.ct.exi.core.values.StringValue;

/**
 * xsi:nil="false" is skipped by default. Canonical EXI (4.4) prohibits pruning
 * it, and INCLUDE_INSIGNIFICANT_XSI_NIL keeps it in other streams.
 */
public class XsiNilFalseCoreTest extends TestCase {

	public void testSkippedByDefault() throws Exception {
		assertXsiNil(false, null);
	}

	public void testIncludeInsignificantXsiNil() throws Exception {
		assertXsiNil(true, EncodingOptions.INCLUDE_INSIGNIFICANT_XSI_NIL);
	}

	public void testCanonical() throws Exception {
		assertXsiNil(true, EncodingOptions.CANONICAL_EXI);
	}

	/** Uses the EXI options grammars, where schemaId is nillable. */
	private static void assertXsiNil(boolean expected, String option)
			throws Exception {
		EXIFactory factory = DefaultEXIFactory.newInstance();
		factory.setGrammars(new AbstractEXIHeader.EXIOptionsHeaderGrammars());
		if (option != null) {
			factory.getEncodingOptions().setOption(option);
		}

		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		EXIBodyEncoder encoder = factory.createEXIBodyEncoder();
		encoder.setOutputStream(baos);
		encoder.encodeStartDocument();
		encoder.encodeStartElement(Constants.W3C_EXI_NS_URI,
				AbstractEXIHeader.HEADER, null);
		encoder.encodeStartElement(Constants.W3C_EXI_NS_URI,
				AbstractEXIHeader.COMMON, null);
		encoder.encodeStartElement(Constants.W3C_EXI_NS_URI,
				AbstractEXIHeader.SCHEMA_ID, null);
		encoder.encodeAttributeXsiNil(new StringValue("false"), null);
		encoder.encodeCharacters(new StringValue("a"));
		encoder.encodeEndElement();
		encoder.encodeEndElement();
		encoder.encodeEndElement();
		encoder.encodeEndDocument();
		encoder.flush();

		EXIBodyDecoder decoder = factory.createEXIBodyDecoder();
		decoder.setInputStream(new ByteArrayInputStream(baos.toByteArray()));
		assertEquals(EventType.START_DOCUMENT, decoder.next());
		decoder.decodeStartDocument();
		for (int i = 0; i < 3; i++) {
			assertEquals(EventType.START_ELEMENT, decoder.next());
			decoder.decodeStartElement();
		}
		EventType event = decoder.next();
		if (expected) {
			assertEquals(EventType.ATTRIBUTE_XSI_NIL, event);
			decoder.decodeAttributeXsiNil();
			assertEquals("false", decoder.getAttributeValue().toString());
			event = decoder.next();
		}
		assertEquals(EventType.CHARACTERS, event);
		assertEquals("a", decoder.decodeCharacters().toString());
	}
}
