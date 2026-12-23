//! Lightweight parsers for timer countdowns, download progress percentages, and durations.

/// Extracts the first percentage value (0..=100) from arbitrary notification text.
/// Returns -1 if no percentage token is present.
pub fn extract_progress_percent(text: &str) -> i32 {
    let bytes = text.as_bytes();
    for i in 0..bytes.len() {
        if bytes[i] == b'%' {
            let mut start = i;
            while start > 0 && bytes[start - 1].is_ascii_digit() {
                start -= 1;
            }
            if start < i {
                if let Ok(val) = text[start..i].parse::<i32>() {
                    if (0..=100).contains(&val) {
                        return val;
                    }
                }
            }
        }
    }
    -1
}

/// Extracts a timer countdown in seconds from text matching `HH:MM:SS` or `MM:SS`.
/// Returns -1 if none is found.
pub fn extract_timer_seconds(text: &str) -> i64 {
    for token in text.split(|c: char| !c.is_ascii_digit() && c != ':') {
        if !token.contains(':') {
            continue;
        }
        let parts: Vec<&str> = token.split(':').filter(|s| !s.is_empty()).collect();
        match parts.as_slice() {
            [mm, ss] => {
                if let (Ok(m), Ok(s)) = (mm.parse::<i64>(), ss.parse::<i64>()) {
                    if s < 60 && m <= 999 {
                        return m * 60 + s;
                    }
                }
            }
            [hh, mm, ss] => {
                if let (Ok(h), Ok(m), Ok(s)) =
                    (hh.parse::<i64>(), mm.parse::<i64>(), ss.parse::<i64>())
                {
                    if m < 60 && s < 60 && h <= 999 {
                        return h * 3600 + m * 60 + s;
                    }
                }
            }
            _ => {}
        }
    }
    -1
}

/// Formats milliseconds as `M:SS` or `H:MM:SS`.
pub fn format_duration_ms(ms: i64) -> String {
    let total_secs = (ms.max(0)) / 1000;
    let h = total_secs / 3600;
    let m = (total_secs % 3600) / 60;
    let s = total_secs % 60;
    if h > 0 {
        format!("{h}:{m:02}:{s:02}")
    } else {
        format!("{m}:{s:02}")
    }
}

/// Classifies notification category heuristically when system metadata is sparse.
/// Return codes: 0=general, 1=call, 2=timer, 3=alarm, 4=download, 5=media, 6=charging
pub fn classify_notification(title: &str, text: &str, pkg: &str) -> i32 {
    let lower_pkg = pkg.to_ascii_lowercase();
    let combined = format!("{} {}", title, text).to_ascii_lowercase();

    if lower_pkg.contains("dialer") || lower_pkg.contains("telecom") || lower_pkg.contains("unicall")
    {
        if combined.contains("call") || combined.contains("incoming") || combined.contains("dialing") {
            return 1;
        }
    }
    if combined.contains("timer") || combined.contains("countdown") {
        return 2;
    }
    if combined.contains("alarm") || combined.contains("snooze") {
        return 3;
    }
    if combined.contains("downloading")
        || combined.contains("downloaded")
        || combined.contains("uploading")
        || (lower_pkg.contains("download") && extract_progress_percent(&combined) >= 0)
    {
        return 4;
    }
    if combined.contains("charging") && extract_progress_percent(&combined) >= 0 {
        return 6;
    }
    0
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_progress_percent() {
        assert_eq!(extract_progress_percent("Downloading update 64%"), 64);
        assert_eq!(extract_progress_percent("100% complete"), 100);
        assert_eq!(extract_progress_percent("No progress here"), -1);
    }

    #[test]
    fn parses_timer_tokens() {
        assert_eq!(extract_timer_seconds("Timer 04:30 remaining"), 270);
        assert_eq!(extract_timer_seconds("1:02:03"), 3723);
        assert_eq!(extract_timer_seconds("hello"), -1);
    }

    #[test]
    fn formats_durations() {
        assert_eq!(format_duration_ms(125_000), "2:05");
        assert_eq!(format_duration_ms(3_723_000), "1:02:03");
        assert_eq!(format_duration_ms(-50), "0:00");
    }
}
