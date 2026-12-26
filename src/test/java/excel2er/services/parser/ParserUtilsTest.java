package excel2er.services.parser;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.fail;
import static org.junit.Assume.assumeTrue;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.poi.ooxml.POIXMLException;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.junit.Test;

import excel2er.Messages;
import excel2er.exceptions.ApplicationException;
import excel2er.models.Configuration;

public class ParserUtilsTest {

	@Test
	public void should_error_occur_when_load_not_exist_file() {
		Configuration conf = new Configuration();
		conf.setInputFilePath("dummy");

		try {
			ParserUtils.getWorkbook(conf);
			fail();
		} catch (ApplicationException e) {
			assertThat(e.getMessage(),
					is(Messages.getMessage("error.file_notfound")));
		}
	}

	@Test
	public void should_error_occur_when_invalid_format_file() throws Exception {
		Configuration conf = new Configuration();
		conf.setInputFilePath(getWorkspaceFilePath("test.docx"));

		try {
			ParserUtils.getWorkbook(conf);
			fail();
		} catch (ApplicationException e) {
			assertThat(
					ExceptionUtils.indexOfThrowable(e, POIXMLException.class) > 0,
					is(true));
		}
	}
	
	@Test
	public void should_get_workspace_when_load_xls_excel_file()
			throws Exception {
		Configuration conf = new Configuration();
		conf.setInputFilePath(getWorkspaceFilePath("oldstyle.xls"));

		Workbook workbook = ParserUtils.getWorkbook(conf);

		assertThat(workbook.getSheetName(0), is("Domain List"));
	}

	@Test
	public void should_get_workspace_when_load_xlsx_excel_file()
			throws Exception {
		Configuration conf = new Configuration();
		conf.setInputFilePath(getWorkspaceFilePath("newstyle.xlsx"));

		Workbook workbook = ParserUtils.getWorkbook(conf);

		assertThat(workbook.getSheetName(0), is("Sheet1"));
	}

    @Test
    public void should_not_modify_xlsx_file_when_closing_workbook()
            throws Exception {
        Path tempFile = copyResourceToTempFile("newstyle.xlsx");
        try {
            byte[] originalBytes = Files.readAllBytes(tempFile);
            Configuration conf = new Configuration();
            conf.setInputFilePath(tempFile.toString());

            try (Workbook workbook = ParserUtils.getWorkbook(conf)) {
                assertThat(workbook.getSheetName(0), is("Sheet1"));
            }

            assertArrayEquals(originalBytes, Files.readAllBytes(tempFile));
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    @Test
    public void should_load_and_close_read_only_xlsx_file()
            throws Exception {
        Path tempFile = copyResourceToTempFile("newstyle.xlsx");
        File file = tempFile.toFile();
        try {
            assumeTrue(file.setReadOnly());
            assumeTrue(!file.canWrite());

            Configuration conf = new Configuration();
            conf.setInputFilePath(tempFile.toString());

            try (Workbook workbook = ParserUtils.getWorkbook(conf)) {
                assertThat(workbook.getSheetName(0), is("Sheet1"));
            }
        } finally {
            file.setWritable(true);
            Files.deleteIfExists(tempFile);
        }
    }

	@Test
	public void should_get_value_from_stringtype_cell() throws Exception {
		Configuration conf = new Configuration();
		conf.setInputFilePath(getWorkspaceFilePath("cellvalues.xls"));

		Workbook wb = ParserUtils.getWorkbook(conf);
		Sheet sheet = wb.getSheetAt(0);

		assertThat(ParserUtils.getCellValue(sheet, 1, "A"), is("abc"));
		assertThat(Double.valueOf(ParserUtils.getCellValue(sheet, 2, "1")),
				is(123.d));
		assertThat(Boolean.valueOf(ParserUtils.getCellValue(sheet, 3, "1")),
				is(true));
		assertThat(ParserUtils.getCellValue(sheet, 4, "A"), is("-"));
		assertThat(ParserUtils.getCellValue(sheet, 5, "A"), is("✓"));
		assertThat(Double.valueOf(ParserUtils.getCellValue(sheet, 6, "A")),
				is(6.d));
		assertThat(Double.valueOf(ParserUtils.getCellValue(sheet, 7, "A")),
				is(123.d));
		assertThat(ParserUtils.getCellValue(sheet, 8, "A"), is("日本語"));
		assertThat(ParserUtils.getCellValue(sheet, 9, "A"), is("50.51"));
		assertThat(Double.valueOf(ParserUtils.getCellValue(sheet, 10, "A")), is(60.d));
	}

	private String getWorkspaceFilePath(String filename) {
		return this.getClass().getResource(filename).getFile();
	}

    private Path copyResourceToTempFile(String filename) throws IOException {
        Path tempFile = Files.createTempFile("parser-utils-test-", "-" + filename);
        try (InputStream in = this.getClass().getResourceAsStream(filename)) {
            Files.copy(in, tempFile, StandardCopyOption.REPLACE_EXISTING);
        }
        return tempFile;
    }
}
