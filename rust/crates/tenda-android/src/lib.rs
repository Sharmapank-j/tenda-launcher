//! Narrow JNI boundary: copies data once per search, owns no Java references across calls.
use jni::{objects::{JObject, JObjectArray, JString}, sys::jintArray, JNIEnv};
use std::{panic::{catch_unwind, AssertUnwindSafe}, ptr};

#[no_mangle]
pub extern "system" fn Java_org_tenda_launcher_core_NativeSearch_rankNative(
    mut env: JNIEnv<'_>, _this: JObject<'_>, labels: JObjectArray<'_>, query: JString<'_>,
) -> jintArray {
    let result = catch_unwind(AssertUnwindSafe(|| -> jni::errors::Result<jintArray> {
        let count = env.get_array_length(&labels)?;
        if count > 20_000 { return Ok(ptr::null_mut()); }
        let query: String = env.get_string(&query)?.into();
        let mut input = Vec::with_capacity(count as usize);
        for i in 0..count {
            let value = env.get_object_array_element(&labels, i)?;
            let value = JString::from(value);
            let label: String = env.get_string(&value)?.into();
            env.delete_local_ref(value)?;
            input.push(label);
        }
        let ranked: Vec<i32> = tenda_core::rank(&input, &query).into_iter().map(|i| i as i32).collect();
        let array = env.new_int_array(ranked.len() as i32)?;
        env.set_int_array_region(&array, 0, &ranked)?;
        Ok(array.into_raw())
    }));
    match result {
        Ok(Ok(value)) => value,
        _ => {
            // Do not propagate a pending Java exception into the fallback path.
            if env.exception_check().unwrap_or(false) { let _ = env.exception_clear(); }
            ptr::null_mut()
        }
    }
}
