package com.du.boardservice;

import com.du.boardservice.model.Board;
import com.du.boardservice.repository.BoardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class BoardServiceApplicationTests {

    @Autowired
    private BoardRepository boardRepository;

    @BeforeEach
    void setUp() {
        // 테스트 전에 데이터 삽입
        Board board = new Board();
        board.setTitle("테스트 제목");
        board.setContent("테스트 내용");
        board.setAuthor("testUser");
        boardRepository.save(board);
    }

    @Test
    void contextLoads() {
    }
}