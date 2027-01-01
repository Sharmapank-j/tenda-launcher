#![forbid(unsafe_code)]
//! Platform-independent, deterministic search, identity, and layout primitives.

pub const PERSONAL_PROFILE_ID: u32 = 0;
pub const MAX_COMPONENT_LEN: usize = 512;

fn normalize(value: &str) -> String {
    value.trim().to_lowercase()
}

fn score_normalized(label: &str, query: &str) -> Option<u8> {
    if query.is_empty() || label == query {
        return Some(0);
    }
    if label.starts_with(query) {
        return Some(10);
    }
    if label.split_whitespace().any(|word| word.starts_with(query)) {
        return Some(20);
    }
    if label.contains(query) {
        return Some(30);
    }
    let mut chars = query.chars();
    let mut next = chars.next();
    for c in label.chars() {
        if next == Some(c) {
            next = chars.next();
        }
    }
    next.is_none().then_some(40)
}

pub fn score(label: &str, query: &str) -> Option<u8> {
    score_normalized(&normalize(label), &normalize(query))
}

pub fn rank(labels: &[String], query: &str) -> Vec<usize> {
    let q = normalize(query);
    let mut hits: Vec<_> = labels
        .iter()
        .enumerate()
        .filter_map(|(i, s)| score_normalized(&normalize(s), &q).map(|v| (v, i)))
        .collect();
    hits.sort_unstable();
    hits.into_iter().map(|(_, i)| i).collect()
}

/// Reusable normalized index so repeated keystroke queries do not re-normalize labels.
#[derive(Debug, Clone, Default)]
pub struct SearchIndex {
    normalized: Vec<String>,
}

impl SearchIndex {
    pub fn new(labels: &[String]) -> Self {
        Self {
            normalized: labels.iter().map(|s| normalize(s)).collect(),
        }
    }

    pub fn len(&self) -> usize {
        self.normalized.len()
    }

    pub fn is_empty(&self) -> bool {
        self.normalized.is_empty()
    }

    pub fn rank(&self, query: &str) -> Vec<usize> {
        let q = normalize(query);
        let mut hits: Vec<_> = self
            .normalized
            .iter()
            .enumerate()
            .filter_map(|(i, s)| score_normalized(s, &q).map(|v| (v, i)))
            .collect();
        hits.sort_unstable();
        hits.into_iter().map(|(_, i)| i).collect()
    }
}

/// Platform-independent app identity binding a component identifier to a profile.
#[derive(Debug, Clone, PartialEq, Eq, Hash)]
pub struct AppKey {
    pub profile_id: u32,
    pub component: String,
}

impl AppKey {
    pub fn new(profile_id: u32, component: impl Into<String>) -> Option<Self> {
        let component = component.into();
        if component.is_empty()
            || component.len() > MAX_COMPONENT_LEN
            || component.trim().is_empty()
            || component.chars().any(char::is_control)
        {
            return None;
        }
        Some(Self {
            profile_id,
            component,
        })
    }

    pub fn personal(component: impl Into<String>) -> Option<Self> {
        Self::new(PERSONAL_PROFILE_ID, component)
    }

    pub fn is_personal(&self) -> bool {
        self.profile_id == PERSONAL_PROFILE_ID
    }
}

/// Filters keys to strictly match the active profile, preventing cross-profile leakage.
pub fn filter_profile(keys: &[AppKey], profile_id: u32) -> Vec<&AppKey> {
    keys.iter().filter(|k| k.profile_id == profile_id).collect()
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct Rect {
    pub x: u16,
    pub y: u16,
    pub w: u16,
    pub h: u16,
}

impl Rect {
    pub fn fits(self, cols: u16, rows: u16) -> bool {
        self.w > 0
            && self.h > 0
            && u32::from(self.x) + u32::from(self.w) <= u32::from(cols)
            && u32::from(self.y) + u32::from(self.h) <= u32::from(rows)
    }

    pub fn overlaps(self, other: Self) -> bool {
        let (x, y, w, h) = (
            u32::from(self.x),
            u32::from(self.y),
            u32::from(self.w),
            u32::from(self.h),
        );
        let (a, b, c, d) = (
            u32::from(other.x),
            u32::from(other.y),
            u32::from(other.w),
            u32::from(other.h),
        );
        w > 0 && h > 0 && c > 0 && d > 0 && x < a + c && a < x + w && y < b + d && b < y + h
    }

    /// Finds the first row-major slot of size `(w, h)` that fits within `(cols, rows)`
    /// without overlapping any occupied rectangle.
    pub fn first_free(occupied: &[Self], w: u16, h: u16, cols: u16, rows: u16) -> Option<Self> {
        if w == 0 || h == 0 || w > cols || h > rows {
            return None;
        }
        let max_y = rows - h;
        let max_x = cols - w;
        for y in 0..=max_y {
            for x in 0..=max_x {
                let candidate = Self { x, y, w, h };
                if occupied.iter().all(|r| !candidate.overlaps(*r)) {
                    return Some(candidate);
                }
            }
        }
        None
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn ranks() {
        assert_eq!(
            rank(&["Calculator".into(), "Cal".into(), "My Cal".into()], "CAL"),
            vec![1, 0, 2]
        );
    }

    #[test]
    fn fuzzy() {
        assert_eq!(score("Camera", "cmr"), Some(40));
        assert_eq!(score("Camera", "xyz"), None);
    }

    #[test]
    fn unicode() {
        assert_eq!(score("École", "éco"), Some(10));
    }

    #[test]
    fn index_matches_rank() {
        let labels: Vec<String> = vec![
            "Settings",
            "My Settings",
            "Camera",
            "Cam",
            "Cam",
            "École",
            "Notes",
        ]
        .into_iter()
        .map(String::from)
        .collect();
        let idx = SearchIndex::new(&labels);
        assert_eq!(idx.len(), labels.len());
        assert!(!idx.is_empty());
        for q in ["", "   ", "cam", "set", "cmr", "éco", "zzz"] {
            assert_eq!(idx.rank(q), rank(&labels, q), "mismatch for query {q:?}");
        }
    }

    #[test]
    fn app_key_and_profile_isolation() {
        assert!(AppKey::personal("").is_none());
        assert!(AppKey::personal("   ").is_none());
        assert!(AppKey::personal("pkg/\nAct").is_none());
        assert!(AppKey::personal("a".repeat(MAX_COMPONENT_LEN + 1)).is_none());
        let p = AppKey::personal("com.example/.Main").unwrap();
        let w = AppKey::new(10, "com.corp/.Secret").unwrap();
        assert!(p.is_personal());
        assert!(!w.is_personal());
        let all = [p.clone(), w];
        assert_eq!(filter_profile(&all, PERSONAL_PROFILE_ID), vec![&p]);
        assert_eq!(filter_profile(&all, 10).len(), 1);
        assert!(filter_profile(&all, 99).is_empty());
    }

    #[test]
    fn geometry() {
        let a = Rect {
            x: 0,
            y: 0,
            w: 2,
            h: 2,
        };
        let b = Rect {
            x: 1,
            y: 1,
            w: 2,
            h: 2,
        };
        assert!(a.overlaps(b));
        assert!(a.fits(4, 4));
        assert!(!b.fits(2, 2));
    }

    #[test]
    fn first_free_placement() {
        let occ = [Rect {
            x: 0,
            y: 0,
            w: 2,
            h: 1,
        }];
        assert_eq!(
            Rect::first_free(&occ, 2, 1, 4, 2),
            Some(Rect {
                x: 2,
                y: 0,
                w: 2,
                h: 1
            })
        );
        assert_eq!(
            Rect::first_free(&occ, 3, 1, 4, 2),
            Some(Rect {
                x: 0,
                y: 1,
                w: 3,
                h: 1
            })
        );
        assert_eq!(Rect::first_free(&occ, 0, 1, 4, 2), None);
        assert_eq!(Rect::first_free(&occ, 5, 1, 4, 2), None);
        let full = [Rect {
            x: 0,
            y: 0,
            w: 4,
            h: 2,
        }];
        assert_eq!(Rect::first_free(&full, 1, 1, 4, 2), None);
    }

    #[test]
    fn overflow() {
        assert!(!Rect {
            x: u16::MAX,
            y: 0,
            w: 1,
            h: 1
        }
        .fits(u16::MAX, 1));
    }
}
