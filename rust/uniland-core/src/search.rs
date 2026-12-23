//! Fuzzy scoring for Pull-to-Send share targets and quick notes.

/// Scores how well `query` matches `candidate`. Higher is better; `-1` means no match.
pub fn fuzzy_score(candidate: &str, query: &str) -> i32 {
    let q = query.trim().to_ascii_lowercase();
    if q.is_empty() {
        return 0;
    }
    let c = candidate.to_ascii_lowercase();
    if c == q {
        return 1000;
    }
    if c.starts_with(&q) {
        return 800 - (c.len() as i32 - q.len() as i32).max(0);
    }
    if let Some(pos) = c.find(&q) {
        return 500 - pos as i32 * 4;
    }
    // Subsequence match
    let mut qi = q.chars().peekable();
    let mut consecutive = 0;
    let mut score = 0;
    for ch in c.chars() {
        if qi.peek() == Some(&ch) {
            qi.next();
            consecutive += 1;
            score += 10 + consecutive * 5;
        } else {
            consecutive = 0;
        }
    }
    if qi.peek().is_none() {
        score
    } else {
        -1
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn ranks_prefix_above_subsequence() {
        assert!(fuzzy_score("WhatsApp", "wha") > fuzzy_score("Telegram", "tm"));
        assert_eq!(fuzzy_score("Notes", "xyz"), -1);
    }
}
