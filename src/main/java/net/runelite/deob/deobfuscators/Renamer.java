/*
 * Copyright (c) 2016-2017, Adam <Adam@sigterm.info>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package net.runelite.deob.deobfuscators;

import java.util.List;
import java.util.Map;

import net.runelite.asm.ClassFile;
import net.runelite.asm.ClassGroup;
import net.runelite.asm.Method;
import net.runelite.asm.signature.util.VirtualMethods;

import static net.runelite.deob.DeobAnnotations.*;
import net.runelite.deob.Deobfuscator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Renamer implements Deobfuscator
{
	private static final Logger logger = LoggerFactory.getLogger(Renamer.class);

	private final Map<net.runelite.asm.pool.Method, String> mappings;

	public Renamer(Map<net.runelite.asm.pool.Method, String> mappings)
	{
		this.mappings = mappings;
	}

	@Override
	public void run(ClassGroup group)
	{
		group.buildClassGraph();
		group.lookup();

		int methods = 0;

		// rename methods
		for (ClassFile cf : group.getClasses())
		{
			for (Method method : cf.getMethods())
			{
				String newName = mappings.get(method.getPoolMethod());

				if (newName == null)
				{
					continue;
				}

				List<Method> virtualMethods = VirtualMethods.getVirtualMethods(method);
				assert !virtualMethods.isEmpty();

				for (Method m : virtualMethods)
				{
					// Add obfuscated name
					if (m.findAnnotation(OBFUSCATED_NAME) == null)
					{
						// TODO ADVO do we hit this.
						m.findAnnotation(OBFUSCATED_NAME, true).setElement(m.getName());
					}

					m.setName(newName);
				}

				methods += virtualMethods.size();
			}
		}

		// Regenerate pool
		for (ClassFile cf : group.getClasses())
		{
			for (Method m : cf.getMethods())
			{
				if (m.getCode() != null)
				{
					m.getCode().getInstructions().regeneratePool();
				}
			}
		}

		logger.info("Renamed {} methods", methods);
	}
}
