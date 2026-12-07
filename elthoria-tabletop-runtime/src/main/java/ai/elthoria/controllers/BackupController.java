package ai.elthoria.controllers;

import ai.elthoria.services.DatabaseBackupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.sql.SQLException;

@Controller("")
public class BackupController {

    @Autowired
    private DatabaseBackupService backupService;



    @GetMapping("/backup")
    public void performBackup() throws Exception {
        try {
            String backupPath = "database_backup.sql";
            backupService.exportDatabase(backupPath);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

}
