package org.dave.CompactMachines.integration.nei;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.nbt.NBTTagCompound;

import org.dave.CompactMachines.reference.Reference;
import org.junit.Assert;
import org.junit.Test;

public class NEIInfoPagesTest {

    @Test
    public void pageTagUsesTheNeiAddItemInfoShape() {
        NBTTagCompound tag = NEIInfoPages.createPageTag("<compactmachines:psd>", "nei.compactmachines.psd");

        Assert.assertEquals("<compactmachines:psd>", tag.getString("filter"));
        Assert.assertEquals("nei.compactmachines.psd", tag.getString("page"));
    }

    @Test
    public void everyRegisteredFilterTargetsACompactMachinesEntry() {
        for (String[] page : NEIInfoPages.PAGES) {
            Assert.assertTrue(page[0], page[0].startsWith("<" + Reference.MOD_ID + ":"));
            Assert.assertTrue(page[0], page[0].endsWith(">"));
            Assert.assertTrue(page[1], page[1].startsWith("nei.compactmachines."));
        }
    }

    @Test
    public void eachMachineSizeHasItsOwnPage() {
        Set<String> machinePages = new HashSet<>();
        for (String[] page : NEIInfoPages.PAGES) {
            if (page[0].startsWith("<" + Reference.MOD_ID + ":machine:")) {
                machinePages.add(page[0]);
                Assert.assertTrue(page[1], page[1].matches("nei\\.compactmachines\\.machine\\.[0-5]"));
            }
        }

        Assert.assertEquals(6, machinePages.size());
    }

    @Test
    public void filtersDoNotOverlap() {
        Set<String> filters = new HashSet<>();
        for (String[] page : NEIInfoPages.PAGES) {
            Assert.assertTrue("Duplicate NEI filter: " + page[0], filters.add(page[0]));
        }
    }

    @Test
    public void everyPageHasAnEnglishTranslation() throws IOException {
        Set<String> keys = new HashSet<>();
        try (InputStream stream = getClass().getClassLoader()
            .getResourceAsStream("assets/compactmachines/lang/en_US.lang")) {
            Assert.assertNotNull("English language file is on the classpath", stream);
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    int separator = line.indexOf('=');
                    if (separator > 0 && !line.startsWith("#")) {
                        keys.add(
                            line.substring(0, separator)
                                .trim());
                    }
                }
            }
        }

        for (String[] page : NEIInfoPages.PAGES) {
            Assert.assertTrue("Missing NEI page translation: " + page[1], keys.contains(page[1]));
        }
    }
}
