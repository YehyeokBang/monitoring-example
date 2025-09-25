package com.monitoringex.app;

import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
public class ApiTestController {

    private final MemberService memberService;

    // 멤버 목록을 조회하는 API
    @GetMapping("/api/members")
    public ResponseEntity<List<Member>> getMembers(final HttpServletRequest request) {
        logHeaders(request);
        log.info("멤버 목록을 조회합니다.");
        final List<Member> members = memberService.findAll();
        return ResponseEntity.ok(members);
    }

    // 새로운 멤버를 추가하는 API
    @PostMapping("/api/members")
    public ResponseEntity<Member> createMember(final HttpServletRequest request) {
        logHeaders(request);
        log.info("새로운 멤버를 추가합니다.");
        memberService.register();
        log.info("멤버 추가가 완료되었습니다.");
        return ResponseEntity.ok().build();
    }

    // 의도적으로 많은 객체를 생성하여 힙 메모리 사용량을 늘리는 테스트 API
    @GetMapping("/api/heap-test")
    public ResponseEntity<String> heapTest(
            @RequestParam(defaultValue = "50000") final int count,
            final HttpServletRequest request
    ) {
        logHeaders(request);
        log.info("{}개의 String 객체를 생성하여 힙 메모리 사용량을 늘립니다.", count);
        final ArrayList<String> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add("test-string-object-" + i);
        }
        final String result = "OK: %d개의 객체 생성이 완료되었습니다.".formatted(count);
        log.info(result);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/api/bad")
    public ResponseEntity<Void> badRequest(final HttpServletRequest request) {
        // 의도적으로 400 Bad Request 응답을 반환하는 테스트 API
        logHeaders(request);
        log.error("의도적인 400 에러를 발생시킵니다.");
        return ResponseEntity.badRequest().build();
    }

    // 의도적으로 예외를 발생시키는 테스트 API
    @GetMapping("/api/error")
    public void error(final HttpServletRequest request) {
        logHeaders(request);
        log.error("의도적인 500 에러를 발생시킵니다.");
        throw new RuntimeException("의도적으로 발생시킨 테스트 예외입니다.");
    }

    // 요청 헤더를 로깅하는 헬퍼 메서드
    private void logHeaders(final HttpServletRequest request) {
        log.info("--- Received Request to {} ---", request.getRequestURI());
        final Enumeration<String> headerNames = request.getHeaderNames();
        if (headerNames != null) {
            while (headerNames.hasMoreElements()) {
                final String headerName = headerNames.nextElement();
                final String headerValue = request.getHeader(headerName);
                // traceparent 헤더를 특별히 강조하여 로깅
                if (headerName.equalsIgnoreCase("traceparent")) {
                    log.info(">>> [Trace Context] {}: {}", headerName, headerValue);
                } else {
                    log.info("Header: {}: {}", headerName, headerValue);
                }
            }
        }
        log.info("------------------------------------");
    }
}
