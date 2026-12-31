using System.Runtime.InteropServices;

namespace BiblePlanner.CoverCheck;

/// <summary>What a window shows, as Windows drew it.</summary>
internal sealed partial class WindowPicture
{
    // Its inside only, with what the compositor draws in it.
    private const uint ClientWithComposition = 3;
    private const int HeaderSize = 40;
    private readonly byte[] _pixels;
    private readonly int _width;
    private readonly int _height;

    private WindowPicture(byte[] pixels, int width, int height) => (_pixels, _width, _height) = (pixels, width, height);

    public Rgb this[int x, int y]
    {
        get
        {
            var at = (y * _width + x) * 4;
            return new Rgb(_pixels[at + 2], _pixels[at + 1], _pixels[at]);
        }
    }

    public static WindowPicture Take(nint window)
    {
        if (!GetClientRect(window, out var area)) throw new InvalidOperationException("The window has no size");
        // The rows from the top, which a negative height means.
        var header = Header(area.Right, -area.Bottom);
        var screen = GetDC(0);
        var target = CreateCompatibleDC(screen);
        var bitmap = CreateDIBSection(target, header, 0, out var bits, 0, 0);
        var before = SelectObject(target, bitmap);
        try
        {
            if (!PrintWindow(window, target, ClientWithComposition)) throw new InvalidOperationException("The window wasn't photographed");
            var pixels = new byte[area.Right * area.Bottom * 4];
            Marshal.Copy(bits, pixels, 0, pixels.Length);
            return new WindowPicture(pixels, area.Right, area.Bottom);
        }
        finally
        {
            SelectObject(target, before);
            DeleteObject(bitmap);
            DeleteDC(target);
            _ = ReleaseDC(0, screen);
        }
    }

    public void Save(string path)
    {
        using var file = new BinaryWriter(File.Create(path));
        file.Write("BM"u8);
        file.Write(14 + HeaderSize + _pixels.Length);
        file.Write(0);
        file.Write(14 + HeaderSize);
        file.Write(Header(_width, -_height));
        file.Write(_pixels);
    }

    // BITMAPINFOHEADER, of 32 bits a pixel.
    private static byte[] Header(int width, int height)
    {
        using var bytes = new MemoryStream(new byte[HeaderSize]);
        using var header = new BinaryWriter(bytes);
        header.Write(HeaderSize);
        header.Write(width);
        header.Write(height);
        header.Write((short)1);
        header.Write((short)32);
        return bytes.ToArray();
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct Area
    {
        public int Left;
        public int Top;
        public int Right;
        public int Bottom;
    }

    [LibraryImport("user32.dll")]
    [return: MarshalAs(UnmanagedType.Bool)]
    private static partial bool GetClientRect(nint window, out Area area);

    [LibraryImport("user32.dll")]
    [return: MarshalAs(UnmanagedType.Bool)]
    private static partial bool PrintWindow(nint window, nint target, uint flags);

    [LibraryImport("user32.dll")]
    private static partial nint GetDC(nint window);

    [LibraryImport("user32.dll")]
    private static partial int ReleaseDC(nint window, nint context);

    [LibraryImport("gdi32.dll")]
    private static partial nint CreateCompatibleDC(nint context);

    [LibraryImport("gdi32.dll")]
    private static partial nint CreateDIBSection(nint context, byte[] header, uint usage, out nint bits, nint section, uint offset);

    [LibraryImport("gdi32.dll")]
    private static partial nint SelectObject(nint context, nint item);

    [LibraryImport("gdi32.dll")]
    [return: MarshalAs(UnmanagedType.Bool)]
    private static partial bool DeleteObject(nint item);

    [LibraryImport("gdi32.dll")]
    [return: MarshalAs(UnmanagedType.Bool)]
    private static partial bool DeleteDC(nint context);
}
