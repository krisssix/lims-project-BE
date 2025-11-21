package cz.mendelu.cenagrivet.utils.parser;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for AttributeConverter.
 */
class AttributeConverterTest {

    @Test
    void testInferTypeFromHeader_File() {
        assertEquals(DataType.FILE, AttributeConverter.inferTypeFromHeader("filename"));
        assertEquals(DataType.FILE, AttributeConverter.inferTypeFromHeader("file_path"));
        assertEquals(DataType.FILE, AttributeConverter.inferTypeFromHeader("data.csv"));
    }

    @Test
    void testInferTypeFromHeader_Date() {
        assertEquals(DataType.DATE, AttributeConverter.inferTypeFromHeader("date"));
        assertEquals(DataType.DATE, AttributeConverter.inferTypeFromHeader("timestamp"));
        assertEquals(DataType.DATE, AttributeConverter.inferTypeFromHeader("time"));
        assertEquals(DataType.DATE, AttributeConverter.inferTypeFromHeader("ts"));
    }

    @Test
    void testInferTypeFromHeader_Boolean() {
        assertEquals(DataType.BOOLEAN, AttributeConverter.inferTypeFromHeader("flag"));
        assertEquals(DataType.BOOLEAN, AttributeConverter.inferTypeFromHeader("enabled"));
        assertEquals(DataType.BOOLEAN, AttributeConverter.inferTypeFromHeader("isActive"));
        assertEquals(DataType.BOOLEAN, AttributeConverter.inferTypeFromHeader("hasValue"));
    }

    @Test
    void testInferTypeFromHeader_Integer() {
        assertEquals(DataType.INTEGER, AttributeConverter.inferTypeFromHeader("count"));
        assertEquals(DataType.INTEGER, AttributeConverter.inferTypeFromHeader("index"));
        assertEquals(DataType.INTEGER, AttributeConverter.inferTypeFromHeader("id"));
        assertEquals(DataType.INTEGER, AttributeConverter.inferTypeFromHeader("number"));
        assertEquals(DataType.INTEGER, AttributeConverter.inferTypeFromHeader("#"));
    }

    @Test
    void testInferTypeFromHeader_Float() {
        assertEquals(DataType.FLOAT, AttributeConverter.inferTypeFromHeader("value"));
        assertEquals(DataType.FLOAT, AttributeConverter.inferTypeFromHeader("measurement"));
        assertEquals(DataType.FLOAT, AttributeConverter.inferTypeFromHeader("amount"));
        assertEquals(DataType.FLOAT, AttributeConverter.inferTypeFromHeader("rate"));
    }

    @Test
    void testInferTypeFromHeader_Text() {
        assertEquals(DataType.TEXT, AttributeConverter.inferTypeFromHeader("name"));
        assertEquals(DataType.TEXT, AttributeConverter.inferTypeFromHeader("description"));
        assertEquals(DataType.TEXT, AttributeConverter.inferTypeFromHeader(""));
        assertEquals(DataType.TEXT, AttributeConverter.inferTypeFromHeader(null));
    }

    @Test
    void testInferTypeFromValue_Boolean() {
        assertEquals(DataType.BOOLEAN, AttributeConverter.inferTypeFromValue("true"));
        assertEquals(DataType.BOOLEAN, AttributeConverter.inferTypeFromValue("false"));
        assertEquals(DataType.BOOLEAN, AttributeConverter.inferTypeFromValue("yes"));
        assertEquals(DataType.BOOLEAN, AttributeConverter.inferTypeFromValue("no"));
        // Note: numeric 0 and 1 are treated as integers, not booleans, in value inference
    }

    @Test
    void testInferTypeFromValue_Integer() {
        assertEquals(DataType.INTEGER, AttributeConverter.inferTypeFromValue("123"));
        assertEquals(DataType.INTEGER, AttributeConverter.inferTypeFromValue("-456"));
        assertEquals(DataType.INTEGER, AttributeConverter.inferTypeFromValue("0"));
    }

    @Test
    void testInferTypeFromValue_Float() {
        assertEquals(DataType.FLOAT, AttributeConverter.inferTypeFromValue("123.45"));
        assertEquals(DataType.FLOAT, AttributeConverter.inferTypeFromValue("-67.89"));
        assertEquals(DataType.FLOAT, AttributeConverter.inferTypeFromValue("3.14"));
    }

    @Test
    void testInferTypeFromValue_Date() {
        assertEquals(DataType.DATE, AttributeConverter.inferTypeFromValue("2023-11-16"));
        assertEquals(DataType.DATE, AttributeConverter.inferTypeFromValue("2023-11-16T10:30:00"));
    }

    @Test
    void testInferTypeFromValue_File() {
        assertEquals(DataType.FILE, AttributeConverter.inferTypeFromValue("data.txt"));
        assertEquals(DataType.FILE, AttributeConverter.inferTypeFromValue("/path/to/file.csv"));
        assertEquals(DataType.FILE, AttributeConverter.inferTypeFromValue("C:\\data\\file.dat"));
    }

    @Test
    void testInferTypeFromValue_Text() {
        assertEquals(DataType.TEXT, AttributeConverter.inferTypeFromValue("hello world"));
        assertEquals(DataType.TEXT, AttributeConverter.inferTypeFromValue("some text"));
    }

    @Test
    void testConvert_Integer() {
        assertEquals(123L, AttributeConverter.convert("123", DataType.INTEGER));
        assertEquals(-456L, AttributeConverter.convert("-456", DataType.INTEGER));
    }

    @Test
    void testConvert_Float() {
        assertEquals(123.45, AttributeConverter.convert("123.45", DataType.FLOAT));
        assertEquals(-67.89, AttributeConverter.convert("-67.89", DataType.FLOAT));
    }

    @Test
    void testConvert_Boolean() {
        assertEquals(true, AttributeConverter.convert("true", DataType.BOOLEAN));
        assertEquals(false, AttributeConverter.convert("false", DataType.BOOLEAN));
        assertEquals(true, AttributeConverter.convert("yes", DataType.BOOLEAN));
        assertEquals(false, AttributeConverter.convert("no", DataType.BOOLEAN));
        assertEquals(true, AttributeConverter.convert("1", DataType.BOOLEAN));
        assertEquals(false, AttributeConverter.convert("0", DataType.BOOLEAN));
    }

    @Test
    void testConvert_Date() {
        Object result = AttributeConverter.convert("2023-11-16", DataType.DATE);
        assertInstanceOf(Instant.class, result);
    }

    @Test
    void testConvert_Text() {
        assertEquals("hello", AttributeConverter.convert("hello", DataType.TEXT));
    }

    @Test
    void testConvert_Null() {
        assertNull(AttributeConverter.convert(null, DataType.TEXT));
        assertNull(AttributeConverter.convert("", DataType.TEXT));
        assertNull(AttributeConverter.convert("  ", DataType.TEXT));
    }

    @Test
    void testConvert_InvalidConversion() {
        assertThrows(IllegalArgumentException.class, () -> 
            AttributeConverter.convert("not_a_number", DataType.INTEGER));
        assertThrows(IllegalArgumentException.class, () -> 
            AttributeConverter.convert("not_a_number", DataType.FLOAT));
        assertThrows(IllegalArgumentException.class, () -> 
            AttributeConverter.convert("invalid_bool", DataType.BOOLEAN));
        assertThrows(IllegalArgumentException.class, () -> 
            AttributeConverter.convert("invalid_date", DataType.DATE));
    }

    @Test
    void testNormalizeHeader() {
        assertEquals("sample_name", AttributeConverter.normalizeHeader("Sample Name"));
        assertEquals("value_1", AttributeConverter.normalizeHeader("Value #1"));
        assertEquals("test_header", AttributeConverter.normalizeHeader("  test-header  "));
        assertEquals("id", AttributeConverter.normalizeHeader("ID"));
        assertEquals("", AttributeConverter.normalizeHeader(""));
        assertEquals("", AttributeConverter.normalizeHeader(null));
    }

    @Test
    void testInferType_PreferHeader() {
        // When header suggests a type, prefer it over value inference
        assertEquals(DataType.INTEGER, AttributeConverter.inferType("count", "3.14"));
        assertEquals(DataType.DATE, AttributeConverter.inferType("timestamp", "123"));
    }

    @Test
    void testInferType_FallbackToValue() {
        // When header is generic, use value inference
        assertEquals(DataType.FLOAT, AttributeConverter.inferType("data", "3.14"));
        assertEquals(DataType.INTEGER, AttributeConverter.inferType("data", "123"));
    }
}