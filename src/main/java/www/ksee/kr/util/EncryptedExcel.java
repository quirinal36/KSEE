package www.ksee.kr.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.security.GeneralSecurityException;
import org.apache.poi.poifs.crypt.EncryptionInfo;
import org.apache.poi.poifs.crypt.EncryptionMode;
import org.apache.poi.poifs.crypt.Encryptor;
import org.apache.poi.poifs.crypt.CipherAlgorithm;
import org.apache.poi.poifs.crypt.HashAlgorithm;
import org.apache.poi.poifs.filesystem.POIFSFileSystem;
import org.apache.poi.ss.usermodel.Workbook;

public final class EncryptedExcel {
    private EncryptedExcel() {}
    public static byte[] write(Workbook workbook, String password) throws IOException {
        if (password == null || password.length() < 12 || password.length() > 128)
            throw new IllegalArgumentException("엑셀 비밀번호는 12~128자로 입력해 주세요.");
        try (POIFSFileSystem fs = new POIFSFileSystem(); ByteArrayOutputStream result = new ByteArrayOutputStream()) {
            EncryptionInfo info = new EncryptionInfo(EncryptionMode.agile, CipherAlgorithm.aes256, HashAlgorithm.sha512, -1, -1, null);
            Encryptor encryptor = info.getEncryptor();
            encryptor.confirmPassword(password);
            try (OutputStream encrypted = encryptor.getDataStream(fs)) { workbook.write(encrypted); }
            fs.writeFilesystem(result);
            return result.toByteArray();
        } catch (GeneralSecurityException ex) { throw new IOException("Encrypted Excel generation failed"); }
    }
}
