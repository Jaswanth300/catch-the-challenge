package verbalrecall;

import java.util.*;

/**
 * Pure Java 26-ary Prefix Tree (Trie) Lexical Index.
 * Provides O(L) exact search, prefix matching, and recursive backtracking
 * for combinatorial sub-anagram identification.
 *
 * @author B Yeswanth Obul Reddy (Reg: 192425205)
 */
public class Trie {

    public static class Node {
        final Node[] children = new Node[26];
        boolean isEndOfWord = false;
    }

    private final Node root = new Node();
    private int wordCount = 0;

    public void insert(String word) {
        if (word == null || word.trim().isEmpty()) return;
        word = word.trim().toUpperCase();

        Node current = root;
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (c < 'A' || c > 'Z') continue;
            int idx = c - 'A';
            if (current.children[idx] == null) {
                current.children[idx] = new Node();
            }
            current = current.children[idx];
        }
        if (!current.isEndOfWord) {
            current.isEndOfWord = true;
            wordCount++;
        }
    }

    public boolean contains(String word) {
        if (word == null || word.trim().isEmpty()) return false;
        word = word.trim().toUpperCase();

        Node current = root;
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (c < 'A' || c > 'Z') return false;
            int idx = c - 'A';
            current = current.children[idx];
            if (current == null) return false;
        }
        return current.isEndOfWord;
    }

    public boolean startsWith(String prefix) {
        if (prefix == null || prefix.trim().isEmpty()) return false;
        prefix = prefix.trim().toUpperCase();

        Node current = root;
        for (int i = 0; i < prefix.length(); i++) {
            char c = prefix.charAt(i);
            if (c < 'A' || c > 'Z') return false;
            int idx = c - 'A';
            current = current.children[idx];
            if (current == null) return false;
        }
        return true;
    }

    public int size() {
        return wordCount;
    }

    /**
     * Recursively identifies all valid dictionary words formed from subsets of the letter pool.
     * Prunes branches immediately when no child exists.
     *
     * @param pool String of candidate letters.
     * @param minLen Minimum length of output words (typically 3).
     * @return Set of valid English dictionary words.
     */
    public Set<String> subAnagrams(String pool, int minLen) {
        Set<String> results = new TreeSet<>();
        if (pool == null || pool.isEmpty()) return results;

        int[] letterCounts = new int[26];
        for (char c : pool.toUpperCase().toCharArray()) {
            if (c >= 'A' && c <= 'Z') {
                letterCounts[c - 'A']++;
            }
        }

        StringBuilder path = new StringBuilder();
        backtrack(root, letterCounts, path, minLen, results);
        return results;
    }

    private void backtrack(Node node, int[] counts, StringBuilder path, int minLen, Set<String> results) {
        if (node.isEndOfWord && path.length() >= minLen) {
            results.add(path.toString());
        }

        for (int i = 0; i < 26; i++) {
            if (counts[i] > 0 && node.children[i] != null) {
                counts[i]--;
                path.append((char) ('A' + i));

                backtrack(node.children[i], counts, path, minLen, results);

                path.deleteCharAt(path.length() - 1);
                counts[i]++;
            }
        }
    }
}
