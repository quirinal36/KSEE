package www.ksee.kr.util;

import static org.junit.Assert.*;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Collections;
import org.apache.poi.poifs.crypt.Decryptor;
import org.apache.poi.poifs.crypt.EncryptionInfo;
import org.apache.poi.poifs.filesystem.POIFSFileSystem;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.Test;
import www.ksee.kr.vo.ApplyVO;

public class EncryptedExcelTest {
    @Test public void passwordRequiredAndOnlyRegistrationFieldsExported() throws Exception {
        ApplyVO item = new ApplyVO(); item.setId(1); item.setTelephone("01012345678");
        item.setUsername("=HYPERLINK(\"bad\")");
        ExcelMaker maker = new ExcelMaker(); maker.makeXlsxSheet("test");
        String[] headers = {"date","type","speaker","country","name","org","position","phone","email"};
        maker.makeHead(headers); maker.makeApplicationBody(Collections.singletonList(item), headers);
        byte[] bytes;
        try { bytes = EncryptedExcel.write(maker.getWb(), "test-only-password"); }
        finally { maker.getWb().close(); }
        try (POIFSFileSystem fs = new POIFSFileSystem(new ByteArrayInputStream(bytes))) {
            Decryptor decryptor = Decryptor.getInstance(new EncryptionInfo(fs));
            assertFalse(decryptor.verifyPassword("wrong"));
            assertTrue(decryptor.verifyPassword("test-only-password"));
            try (InputStream input = decryptor.getDataStream(fs); XSSFWorkbook workbook = new XSSFWorkbook(input)) {
                assertEquals(9, workbook.getSheetAt(0).getRow(2).getLastCellNum());
                Cell phone = workbook.getSheetAt(0).getRow(2).getCell(7);
                assertEquals(CellType.STRING, phone.getCellTypeEnum());
                assertEquals("01012345678", phone.getStringCellValue());
                assertEquals(CellType.STRING, workbook.getSheetAt(0).getRow(2).getCell(4).getCellTypeEnum());
            }
        }
    }
    @Test(expected=IllegalArgumentException.class) public void refusesWeakPassword() throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) { EncryptedExcel.write(workbook, "123"); }
    }
}
