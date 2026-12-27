#![forbid(unsafe_code)]
//! Platform-independent, deterministic search and layout primitives.

pub fn score(label: &str, query: &str) -> Option<u8> {
    let label = label.trim().to_lowercase();
    let query = query.trim().to_lowercase();
    if query.is_empty() || label == query { return Some(0); }
    if label.starts_with(query.as_str()) { return Some(10); }
    if label.split_whitespace().any(|word| word.starts_with(query.as_str())) { return Some(20); }
    if label.contains(query.as_str()) { return Some(30); }
    let mut chars = query.chars();
    let mut next = chars.next();
    for c in label.chars() { if next == Some(c) { next = chars.next(); } }
    next.is_none().then_some(40)
}

pub fn rank(labels: &[String], query: &str) -> Vec<usize> {
    let mut hits: Vec<_> = labels.iter().enumerate().filter_map(|(i, s)| score(s, query).map(|v| (v, i))).collect();
    hits.sort_unstable();
    hits.into_iter().map(|(_, i)| i).collect()
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct Rect { pub x: u16, pub y: u16, pub w: u16, pub h: u16 }
impl Rect {
    pub fn fits(self, cols: u16, rows: u16) -> bool {
        self.w > 0 && self.h > 0 && u32::from(self.x) + u32::from(self.w) <= u32::from(cols) && u32::from(self.y) + u32::from(self.h) <= u32::from(rows)
    }
    pub fn overlaps(self, other: Self) -> bool {
        let (x,y,w,h) = (u32::from(self.x),u32::from(self.y),u32::from(self.w),u32::from(self.h));
        let (a,b,c,d) = (u32::from(other.x),u32::from(other.y),u32::from(other.w),u32::from(other.h));
        w > 0 && h > 0 && c > 0 && d > 0 && x < a+c && a < x+w && y < b+d && b < y+h
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test] fn ranks() { assert_eq!(rank(&["Calculator".into(),"Cal".into(),"My Cal".into()],"CAL"),vec![1,0,2]); }
    #[test] fn fuzzy() { assert_eq!(score("Camera","cmr"),Some(40)); assert_eq!(score("Camera","xyz"),None); }
    #[test] fn unicode() { assert_eq!(score("École","éco"),Some(10)); }
    #[test] fn geometry() { let a=Rect{x:0,y:0,w:2,h:2}; let b=Rect{x:1,y:1,w:2,h:2}; assert!(a.overlaps(b)); assert!(a.fits(4,4)); assert!(!b.fits(2,2)); }
    #[test] fn overflow() { assert!(!Rect{x:u16::MAX,y:0,w:1,h:1}.fits(u16::MAX,1)); }
}
