//! Activity priority ranking, state reduction, and Dual-Island pairing logic.

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum ActivityKind {
    Call = 100,
    Timer = 85,
    Alarm = 80,
    CameraRecording = 78,
    Media = 70,
    Download = 60,
    Notification = 45,
    Charging = 35,
    DeviceStatus = 30,
    Idle = 0,
}

impl ActivityKind {
    pub fn from_code(code: i32) -> Self {
        match code {
            0 => Self::Call,
            1 => Self::Timer,
            2 => Self::Alarm,
            3 => Self::CameraRecording,
            4 => Self::Media,
            5 => Self::Download,
            6 => Self::Notification,
            7 => Self::Charging,
            8 => Self::DeviceStatus,
            _ => Self::Idle,
        }
    }

    pub fn base_priority(self) -> i32 {
        self as i32
    }
}

/// Given parallel arrays of kind codes, urgency flags (1 = ongoing/active), and timestamps,
/// returns `[primary_index, secondary_index]` where `-1` means none.
pub fn pick_dual_island_indices(kinds: &[i32], urgencies: &[i32], timestamps: &[i64]) -> [i32; 2] {
    let n = kinds.len().min(urgencies.len()).min(timestamps.len());
    if n == 0 {
        return [-1, -1];
    }

    let mut ranked: Vec<(i32, i64, usize)> = (0..n)
        .map(|i| {
            let base = ActivityKind::from_code(kinds[i]).base_priority();
            let boost = if urgencies[i] > 0 { 20 } else { 0 };
            (base + boost, timestamps[i], i)
        })
        .collect();

    ranked.sort_by(|a, b| b.0.cmp(&a.0).then_with(|| b.1.cmp(&a.1)));

    let primary = ranked[0].2 as i32;
    let secondary = if ranked.len() > 1 { ranked[1].2 as i32 } else { -1 };
    [primary, secondary]
}

/// Computes an adaptive spring pill width in dp from text length and compact activity kind.
pub fn compute_pill_width_dp(base_width_dp: f32, char_count: i32, has_secondary_icon: bool) -> f32 {
    let extra_chars = (char_count - 6).max(0) as f32;
    let icon_pad = if has_secondary_icon { 26.0 } else { 0.0 };
    (base_width_dp + extra_chars * 4.5 + icon_pad).clamp(112.0, 286.0)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn prioritizes_call_over_media_and_notification() {
        let kinds = [4, 6, 0, 7]; // media, notif, call, charging
        let urgency = [1, 0, 1, 0];
        let ts = [100, 200, 50, 300];
        assert_eq!(pick_dual_island_indices(&kinds, &urgency, &ts), [2, 0]);
    }

    #[test]
    fn returns_single_when_only_one_activity() {
        assert_eq!(pick_dual_island_indices(&[4], &[1], &[10]), [0, -1]);
    }

    #[test]
    fn empty_returns_minus_one() {
        assert_eq!(pick_dual_island_indices(&[], &[], &[]), [-1, -1]);
    }
}
