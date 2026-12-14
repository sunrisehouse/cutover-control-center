package com.cutover;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/**
 * 서버 폴더(cutover.import-dir, 기본 ./import)에 둔 시나리오·채팅 파일을 화면에서 불러오기.
 * 브라우저에서 서버로 올리는(업로드) 대신 서버가 가진 파일을 내려받기만 하므로 PC 보안 프로그램의 첨부 차단을 받지 않음.
 * 읽기 전용이며, 폴더 바로 아래의 xlsx·xlsm·txt·tsv·csv 파일만 다룸.
 */
@RestController
@RequestMapping("/api/files")
public class ImportController {

    private static final Set<String> EXT = Set.of("xlsx", "xlsm", "txt", "tsv", "csv");
    private final Path dir;

    public ImportController(@Value("${cutover.import-dir:./import}") String dir) throws IOException {
        this.dir = Paths.get(dir).toAbsolutePath().normalize();
        Files.createDirectories(this.dir);
    }

    @GetMapping
    public Map<String, Object> list() throws IOException {
        List<Map<String, Object>> files = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir)) {
            for (Path p : (Iterable<Path>) s.sorted()::iterator) {
                if (!Files.isRegularFile(p) || !EXT.contains(ext(p))) continue;
                files.add(Map.of("name", p.getFileName().toString(), "size", Files.size(p), "modified", Files.getLastModifiedTime(p).toMillis()));
            }
        }
        return Map.of("dir", dir.toString(), "files", files);
    }

    @GetMapping("/raw")
    public ResponseEntity<byte[]> raw(@RequestParam String name) throws IOException {
        Path p = dir.resolve(name).normalize();
        if (!p.getParent().equals(dir) || !EXT.contains(ext(p)) || !Files.isRegularFile(p)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).body(Files.readAllBytes(p));
    }

    private static String ext(Path p) {
        String n = p.getFileName().toString();
        int i = n.lastIndexOf('.');
        return i < 0 ? "" : n.substring(i + 1).toLowerCase(Locale.ROOT);
    }
}
