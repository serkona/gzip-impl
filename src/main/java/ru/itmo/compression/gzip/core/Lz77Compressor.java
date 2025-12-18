package ru.itmo.compression.gzip.core;

import ru.itmo.compression.gzip.tokens.Literal;
import ru.itmo.compression.gzip.tokens.Lz77Token;
import ru.itmo.compression.gzip.tokens.Match;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Lz77Compressor {
    private static final int WINDOW_SIZE = 32768; // 32KB
    private static final int MIN_MATCH = 3;
    private static final int MAX_MATCH = 258;
    private static final int HASH_SIZE = 32768; // Power of 2 for masking

    public List<Lz77Token> compress(byte[] input) {
        List<Lz77Token> tokens = new ArrayList<>();
        int[] head = new int[HASH_SIZE];
        int[] prev = new int[input.length]; // Chains for collisions/windows
        
        Arrays.fill(head, -1);

        int pos = 0;
        while (pos < input.length) {
            int matchLen = 0;
            int matchDist = 0;

            // Ищем совпадение только если осталось хотя бы MIN_MATCH байт
            if (pos + MIN_MATCH <= input.length) {
                int h = ((input[pos] & 0xFF) << 5) ^ (input[pos + 1] & 0xFF);
                h = h ^ (input[pos + 2] & 0xFF);
                h = h & (HASH_SIZE - 1); 
                
                int matchPos = head[h];
                
                prev[pos] = head[h];
                head[h] = pos;

                int chainLen = 0;
                int maxChain = 256; 

                while (matchPos != -1 && chainLen < maxChain && (pos - matchPos) < WINDOW_SIZE) {
                    if (input[matchPos] == input[pos] && 
                        input[matchPos + 1] == input[pos + 1] && 
                        input[matchPos + 2] == input[pos + 2]) {
                        
                        int len = 0;
                        while (len < MAX_MATCH && (pos + len) < input.length && 
                               input[matchPos + len] == input[pos + len]) {
                            len++;
                        }
                        
                        if (len > matchLen) {
                            matchLen = len;
                            matchDist = pos - matchPos;
                            if (matchLen == MAX_MATCH) break;
                        }
                    }
                    matchPos = prev[matchPos];
                    chainLen++;
                }
            }

            if (matchLen >= MIN_MATCH) {
                tokens.add(new Match(matchDist, matchLen));
                
                int end = Math.min(pos + matchLen, input.length - MIN_MATCH + 1); 
                
                for (int i = pos + 1; i < pos + matchLen && i + 2 < input.length; i++) {
                     int h = ((input[i] & 0xFF) << 5) ^ (input[i + 1] & 0xFF);
                     h = h ^ (input[i + 2] & 0xFF);
                     h = h & (HASH_SIZE - 1);
                     prev[i] = head[h];
                     head[h] = i;
                }
                
                pos += matchLen;
            } else {
                tokens.add(new Literal(input[pos]));
                pos++;
            }
        }
        return tokens;
    }
}

