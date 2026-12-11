package com.tallvik.ledger.archive;

import com.tallvik.ledger.security.CallerContext;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/archives")
public class ArchiveController {

    private final YearEndArchiveService archives;
    private final ArchiveIndex index;
    private final CallerContext caller;

    public ArchiveController(YearEndArchiveService archives, ArchiveIndex index, CallerContext caller) {
        this.archives = archives;
        this.index = index;
        this.caller = caller;
    }

    @GetMapping
    public List<ArchiveIndex.Entry> list(HttpServletRequest request) {
        return index.forCustomer(caller.customerId(request));
    }

    @PostMapping
    public ArchiveIndex.Entry create(
            HttpServletRequest request, @RequestParam String firmId, @RequestParam int year) throws Exception {
        return archives.create(caller.customerId(request), firmId, year);
    }

    @GetMapping("/{archiveId}/content")
    public ResponseEntity<byte[]> content(@PathVariable String archiveId) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(archives.read(archiveId));
    }
}
