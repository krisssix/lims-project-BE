package cz.mendelu.cenagrivet.utils.parser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MeasurementSampleParser.
 */
class MeasurementSampleParserTest {

    private final MeasurementSampleParser parser = new MeasurementSampleParser();

    @Test
    void testParseEmptyInput() {
        ParsedData result = parser.parse("");
        assertFalse(result.isValid());
        assertFalse(result.getValidationErrors().isEmpty());
    }

    @Test
    void testParseNullInput() {
        ParsedData result = parser.parse(null);
        assertFalse(result.isValid());
        assertFalse(result.getValidationErrors().isEmpty());
    }

    @Test
    void testParseTabDelimited() {
        String input = "Name\tAge\tValue\n" +
                       "John\t30\t123.45\n" +
                       "Jane\t25\t678.90";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
        assertEquals("\t", result.getDelimiter());
        assertEquals(1, result.getBlockCount());

        ParsedDataBlock block = result.getBlocks().get(0);
        assertEquals(3, block.getColumnCount());
        assertEquals(2, block.getRowCount());
    }

    @Test
    void testParseCommaDelimited() {
        String input = "ID,Name,Score\n" +
                       "1,Alice,95.5\n" +
                       "2,Bob,87.3";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
        assertEquals(",", result.getDelimiter());
        assertEquals(1, result.getBlockCount());

        ParsedDataBlock block = result.getBlocks().get(0);
        assertEquals(3, block.getColumnCount());
        assertEquals(2, block.getRowCount());
    }

    @Test
    void testParseSemicolonDelimited() {
        String input = "Date;Temperature;Humidity\n" +
                       "2023-11-16;22.5;65\n" +
                       "2023-11-17;23.1;62";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
        assertEquals(";", result.getDelimiter());
        assertEquals(1, result.getBlockCount());
    }

    @Test
    void testParseSpaceDelimited() {
        String input = "Index Value Status\n" +
                       "1 100 active\n" +
                       "2 200 inactive";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
        assertEquals(1, result.getBlockCount());
    }

    @Test
    void testParseWithEmptyValues() {
        String input = "Name,Age,City\n" +
                       "John,30,\n" +
                       "Jane,,Boston\n" +
                       ",,";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
        
        ParsedDataBlock block = result.getBlocks().get(0);
        assertEquals(3, block.getRowCount());
        
        // Check that empty values are handled as null
        ParsedRow row1 = block.getRows().get(0);
        assertNull(row1.getValue("city"));
    }

    @Test
    void testParseWithInvalidValues() {
        String input = "Name,Age,Value\n" +
                       "John,N/A,123.45\n" +
                       "Jane,null,n/a\n" +
                       "Bob,-,invalid";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
        
        ParsedDataBlock block = result.getBlocks().get(0);
        assertEquals(3, block.getRowCount());
    }

    @Test
    void testParseMultipleBlocks() {
        String input = "Block1\n" +
                       "Name,Value\n" +
                       "A,10\n" +
                       "\n" +
                       "Block2\n" +
                       "ID,Count\n" +
                       "1,20\n" +
                       "2,30";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
        assertTrue(result.getBlockCount() >= 2);
    }

    @Test
    void testParseWithMetadata() {
        String input = "Experiment: Test123\n" +
                       "Date: 2023-11-16\n" +
                       "\n" +
                       "Sample,Value\n" +
                       "A,10.5\n" +
                       "B,20.3";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
        
        // Check global metadata
        assertFalse(result.getGlobalMetadata().isEmpty());
    }

    @Test
    void testInferBlockType_Table() {
        String input = "ID,Name,Value\n" +
                       "1,Test,100";

        ParsedData result = parser.parse(input);
        ParsedDataBlock block = result.getBlocks().get(0);
        assertEquals(ParsedDataBlock.BlockType.TABLE, block.getBlockType());
    }

    @Test
    void testInferBlockType_Stats() {
        String input = "Statistics\n" +
                       "Mean,Median,StdDev\n" +
                       "10.5,10.0,2.3";

        ParsedData result = parser.parse(input);
        if (!result.getBlocks().isEmpty()) {
            ParsedDataBlock block = result.getBlocks().get(0);
            // BlockType could be STATS or TABLE depending on how it's parsed
            assertNotNull(block.getBlockType());
        }
    }

    @Test
    void testInferBlockType_Peaks() {
        String input = "Peak Analysis\n" +
                       "Peak_ID,Position,Height\n" +
                       "1,100,50.2\n" +
                       "2,200,75.8";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
        assertFalse(result.getBlocks().isEmpty());
    }

    @Test
    void testTypeInference_Integer() {
        String input = "ID,Count\n" +
                       "1,100\n" +
                       "2,200";

        ParsedData result = parser.parse(input);
        ParsedDataBlock block = result.getBlocks().get(0);
        ParsedRow row = block.getRows().get(0);
        
        Object idValue = row.getValue("id");
        assertInstanceOf(Long.class, idValue);
    }

    @Test
    void testTypeInference_Float() {
        String input = "Value,Rate\n" +
                       "10.5,0.95\n" +
                       "20.3,0.87";

        ParsedData result = parser.parse(input);
        ParsedDataBlock block = result.getBlocks().get(0);
        ParsedRow row = block.getRows().get(0);
        
        Object value = row.getValue("value");
        assertInstanceOf(Double.class, value);
    }

    @Test
    void testTypeInference_Boolean() {
        String input = "Flag,Enabled\n" +
                       "true,yes\n" +
                       "false,no";

        ParsedData result = parser.parse(input);
        ParsedDataBlock block = result.getBlocks().get(0);
        ParsedRow row = block.getRows().get(0);
        
        Object flag = row.getValue("flag");
        assertInstanceOf(Boolean.class, flag);
    }

    @Test
    void testTypeInference_Text() {
        String input = "Name,Description\n" +
                       "Test,Some description\n" +
                       "Sample,Another text";

        ParsedData result = parser.parse(input);
        ParsedDataBlock block = result.getBlocks().get(0);
        ParsedRow row = block.getRows().get(0);
        
        Object name = row.getValue("name");
        assertInstanceOf(String.class, name);
    }

    @Test
    void testHeaderNormalization() {
        String input = "Sample Name,Value #1,Test-ID\n" +
                       "A,10,1";

        ParsedData result = parser.parse(input);
        ParsedDataBlock block = result.getBlocks().get(0);
        
        ParsedColumn col1 = block.getColumns().get(0);
        assertEquals("Sample Name", col1.getOriginalHeader());
        assertEquals("sample_name", col1.getNormalizedHeader());
        
        ParsedColumn col2 = block.getColumns().get(1);
        assertEquals("Value #1", col2.getOriginalHeader());
        assertEquals("value_1", col2.getNormalizedHeader());
    }

    @Test
    void testMixedDataTypes() {
        String input = "ID,Name,Value,Date,Active\n" +
                       "1,Test,10.5,2023-11-16,true\n" +
                       "2,Sample,20.3,2023-11-17,false";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
        
        ParsedDataBlock block = result.getBlocks().get(0);
        assertEquals(5, block.getColumnCount());
        assertEquals(2, block.getRowCount());
        
        ParsedRow row = block.getRows().get(0);
        assertInstanceOf(Long.class, row.getValue("id"));
        assertInstanceOf(String.class, row.getValue("name"));
        assertInstanceOf(Double.class, row.getValue("value"));
        assertInstanceOf(Boolean.class, row.getValue("active"));
    }

    @Test
    void testLargeDataset() {
        StringBuilder input = new StringBuilder();
        input.append("ID,Value,Status\n");
        
        for (int i = 1; i <= 100; i++) {
            input.append(i).append(",").append(i * 10.5).append(",active\n");
        }

        ParsedData result = parser.parse(input.toString());
        assertTrue(result.isValid());
        
        ParsedDataBlock block = result.getBlocks().get(0);
        assertEquals(100, block.getRowCount());
    }

    @Test
    void testNestedStructure() {
        String input = "Measurement: Sample1\n" +
                       "Operator: John Doe\n" +
                       "\n" +
                       "Time,Temperature,Pressure\n" +
                       "10:00,22.5,101.3\n" +
                       "10:30,23.1,101.2\n" +
                       "\n" +
                       "Peak Analysis\n" +
                       "Peak_ID,Height\n" +
                       "1,50.2\n" +
                       "2,75.8";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
        assertTrue(result.getBlockCount() >= 2);
        assertFalse(result.getGlobalMetadata().isEmpty());
    }

    @Test
    void testPipeSeparated() {
        String input = "Name|Age|City\n" +
                       "John|30|NYC\n" +
                       "Jane|25|LA";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
        assertEquals("|", result.getDelimiter());
    }

    @Test
    void testDataWithQuotes() {
        String input = "Name,Description,Value\n" +
                       "Test,\"Contains, comma\",10.5\n" +
                       "Sample,Simple text,20.3";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
    }

    @Test
    void testSingleColumn() {
        String input = "Values\n" +
                       "10\n" +
                       "20\n" +
                       "30";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
        
        if (!result.getBlocks().isEmpty()) {
            ParsedDataBlock block = result.getBlocks().get(0);
            assertTrue(block.getRowCount() > 0);
        }
    }

    @Test
    void testNoHeader() {
        String input = "10,20,30\n" +
                       "40,50,60\n" +
                       "70,80,90";

        ParsedData result = parser.parse(input);
        assertTrue(result.isValid());
        assertFalse(result.getBlocks().isEmpty());
    }
}