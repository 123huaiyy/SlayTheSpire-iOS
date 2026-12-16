#ifndef SVMONO_ZIP_ARCHIVE_H
#define SVMONO_ZIP_ARCHIVE_H

#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

// Extracts a standard ZIP archive (STORE and DEFLATE via system zlib) into dest_dir.
// Protects against zip-slip path traversal. Returns 0 on success, non-zero error code otherwise.
int sv_zip_extract_to_dir(const char *zip_path, const char *dest_dir, char *err_buf, size_t err_buf_size);

// Reads a single entry (or the first matching suffix if match_mode == 1, or case-insensitive exact if match_mode == 0)
// from a ZIP/JAR file into a newly malloc'd buffer (caller frees). Returns 0 on success.
int sts1_zip_read_entry(const char *zip_path,
                        const char *target_name,
                        int suffix_match,
                        uint8_t **out_buf,
                        size_t *out_len);

#ifdef __cplusplus
}
#endif

#endif // SVMONO_ZIP_ARCHIVE_H
