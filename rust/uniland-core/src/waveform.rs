//! Deterministic smooth waveform synthesis for active media pills.

use std::f32::consts::TAU;

/// Generates `bar_count` normalized amplitudes in `[0.18, 1.0]` for the compact island equalizer.
pub fn generate_waveform(phase: f32, bar_count: usize, playing: bool, energy: f32) -> Vec<f32> {
    if bar_count == 0 {
        return Vec::new();
    }
    if !playing {
        return vec![0.2; bar_count];
    }
    let clamped_energy = energy.clamp(0.25, 1.0);
    (0..bar_count)
        .map(|i| {
            let t = i as f32 / bar_count as f32;
            let wave1 = (phase * 2.1 + t * TAU * 1.4).sin() * 0.5 + 0.5;
            let wave2 = (phase * 3.7 - t * TAU * 2.1).cos() * 0.5 + 0.5;
            let envelope = 1.0 - (t - 0.5).abs() * 0.6;
            let raw = (wave1 * 0.6 + wave2 * 0.4) * envelope * clamped_energy;
            raw.clamp(0.2, 1.0)
        })
        .collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn waveform_respects_bounds() {
        let bars = generate_waveform(1.23, 5, true, 0.9);
        assert_eq!(bars.len(), 5);
        for v in bars {
            assert!((0.2..=1.0).contains(&v));
        }
    }

    #[test]
    fn paused_waveform_is_flat_low() {
        let bars = generate_waveform(5.0, 4, false, 1.0);
        assert_eq!(bars, vec![0.2; 4]);
    }
}
