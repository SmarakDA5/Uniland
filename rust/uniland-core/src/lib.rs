pub mod activity;
pub mod parser;
pub mod search;
pub mod waveform;

use jni::objects::{JClass, JFloatArray, JIntArray, JLongArray, JString};
use jni::sys::{jboolean, jfloat, jint, jlong, jstring, JNI_TRUE};
use jni::JNIEnv;

#[no_mangle]
pub extern "system" fn Java_com_smarak_core_rust_UnilandNative_pickDualIslandIndices(
    env: JNIEnv,
    _class: JClass,
    kinds: JIntArray,
    urgencies: JIntArray,
    timestamps: JLongArray,
) -> jni::sys::jintArray {
    let k_len = env.get_array_length(&kinds).unwrap_or(0) as usize;
    let u_len = env.get_array_length(&urgencies).unwrap_or(0) as usize;
    let t_len = env.get_array_length(&timestamps).unwrap_or(0) as usize;

    let mut k_buf = vec![0i32; k_len];
    let mut u_buf = vec![0i32; u_len];
    let mut t_buf = vec![0i64; t_len];

    let _ = env.get_int_array_region(&kinds, 0, &mut k_buf);
    let _ = env.get_int_array_region(&urgencies, 0, &mut u_buf);
    let _ = env.get_long_array_region(&timestamps, 0, &mut t_buf);

    let pair = activity::pick_dual_island_indices(&k_buf, &u_buf, &t_buf);
    let out = env.new_int_array(2).expect("alloc int array");
    let _ = env.set_int_array_region(&out, 0, &pair);
    out.into_raw()
}

#[no_mangle]
pub extern "system" fn Java_com_smarak_core_rust_UnilandNative_computePillWidthDp(
    _env: JNIEnv,
    _class: JClass,
    base_width_dp: jfloat,
    char_count: jint,
    has_secondary_icon: jboolean,
) -> jfloat {
    activity::compute_pill_width_dp(base_width_dp, char_count, has_secondary_icon == JNI_TRUE)
}

#[no_mangle]
pub extern "system" fn Java_com_smarak_core_rust_UnilandNative_extractProgressPercent(
    mut env: JNIEnv,
    _class: JClass,
    text: JString,
) -> jint {
    let s: String = env.get_string(&text).map(Into::into).unwrap_or_default();
    parser::extract_progress_percent(&s)
}

#[no_mangle]
pub extern "system" fn Java_com_smarak_core_rust_UnilandNative_extractTimerSeconds(
    mut env: JNIEnv,
    _class: JClass,
    text: JString,
) -> jlong {
    let s: String = env.get_string(&text).map(Into::into).unwrap_or_default();
    parser::extract_timer_seconds(&s)
}

#[no_mangle]
pub extern "system" fn Java_com_smarak_core_rust_UnilandNative_formatDurationMs(
    env: JNIEnv,
    _class: JClass,
    ms: jlong,
) -> jstring {
    let formatted = parser::format_duration_ms(ms);
    env.new_string(formatted)
        .expect("alloc string")
        .into_raw()
}

#[no_mangle]
pub extern "system" fn Java_com_smarak_core_rust_UnilandNative_classifyNotification(
    mut env: JNIEnv,
    _class: JClass,
    title: JString,
    text: JString,
    pkg: JString,
) -> jint {
    let t: String = env.get_string(&title).map(Into::into).unwrap_or_default();
    let b: String = env.get_string(&text).map(Into::into).unwrap_or_default();
    let p: String = env.get_string(&pkg).map(Into::into).unwrap_or_default();
    parser::classify_notification(&t, &b, &p)
}

#[no_mangle]
pub extern "system" fn Java_com_smarak_core_rust_UnilandNative_generateWaveform(
    env: JNIEnv,
    _class: JClass,
    phase: jfloat,
    bar_count: jint,
    playing: jboolean,
    energy: jfloat,
) -> jni::sys::jfloatArray {
    let count = bar_count.clamp(0, 64) as usize;
    let bars = waveform::generate_waveform(phase, count, playing == JNI_TRUE, energy);
    let out: JFloatArray = env.new_float_array(bars.len() as i32).expect("alloc float array");
    let _ = env.set_float_array_region(&out, 0, &bars);
    out.into_raw()
}

#[no_mangle]
pub extern "system" fn Java_com_smarak_core_rust_UnilandNative_fuzzyScore(
    mut env: JNIEnv,
    _class: JClass,
    candidate: JString,
    query: JString,
) -> jint {
    let c: String = env.get_string(&candidate).map(Into::into).unwrap_or_default();
    let q: String = env.get_string(&query).map(Into::into).unwrap_or_default();
    search::fuzzy_score(&c, &q)
}
